/* =========================================================================
   CommuteMate — page interactions
   One file, loaded on every page. Each block no-ops unless its markup exists,
   so behaviour is progressive: the server-rendered pages work without JS.
   Class names toggled here match the Lovable prototype's Tailwind classes.
   ========================================================================= */
(function () {
  "use strict";

  document.addEventListener("DOMContentLoaded", function () {
    initAuthToggle();
    initAvailableRides();
    initCreateRide();
    initChatUnreadIndicators();
    initExternalDashboardData();
  });

  function swapClasses(el, remove, add) {
    remove.forEach(function (c) { el.classList.remove(c); });
    add.forEach(function (c) { el.classList.add(c); });
  }

  function initChatUnreadIndicators() {
    var dashboard = document.querySelector("[data-chat-dashboard]");
    if (!dashboard) return;

    dashboard.querySelectorAll("[data-chat-link]").forEach(function (link) {
      link.addEventListener("click", function () {
        var rideId = link.getAttribute("data-ride-id");
        if (!rideId) return;

        dashboard.querySelectorAll("[data-chat-unread-dot]").forEach(function (dot) {
          if (dot.getAttribute("data-ride-id") === rideId) {
            dot.remove();
          }
        });
      });
    });

    window.addEventListener("pageshow", function (event) {
      if (event.persisted) {
        window.location.reload();
      }
    });
  }

  /* ---------------------------------------------------------- auth page */
  var TAB_ACTIVE = ["bg-background", "text-foreground", "shadow-sm"];
  var TAB_INACTIVE = ["text-muted-foreground"];

  function initAuthToggle() {
    var form = document.querySelector("[data-auth-form]");
    if (!form) return;

    var modeInput = form.querySelector("input[name='mode']");
    var tabs = form.querySelectorAll("[data-mode]");
    var signupOnly = form.querySelectorAll("[data-signup-only]");
    var loginOnly = form.querySelectorAll("[data-login-only]");
    var title = form.querySelector("[data-auth-title]");
    var subtitle = form.querySelector("[data-auth-subtitle]");
    var submitBtn = form.querySelector("[data-auth-submit]");

    function setMode(mode, isUserAction) {
      modeInput.value = mode;
      // Login submits to Spring Security's form login; sign-up to /register
      form.setAttribute("action", mode === "signup" ? "/register" : "/login");
      tabs.forEach(function (t) {
        if (t.getAttribute("data-mode") === mode) {
          swapClasses(t, TAB_INACTIVE, TAB_ACTIVE);
        } else {
          swapClasses(t, TAB_ACTIVE, TAB_INACTIVE);
        }
      });
      var signup = mode === "signup";
      signupOnly.forEach(function (el) { el.style.display = signup ? "" : "none"; });
      // "Keep me signed in" only means anything on the login form
      loginOnly.forEach(function (el) { el.style.display = signup ? "none" : ""; });
      if (title) title.textContent = signup ? "Create your account" : "Welcome back";
      if (subtitle) {
        subtitle.textContent = signup
          ? "Verified SFU students only. Takes about a minute."
          : "Log in to see today's rides up the mountain.";
      }
      if (submitBtn) submitBtn.textContent = signup ? "Create account" : "Log in";

      // Server-rendered error/success banners belong to the mode the page
      // loaded with (e.g. a failed /login redirect); a manual tab switch
      // leaves that state behind, so clear them instead of carrying them over.
      if (isUserAction) {
        form.querySelectorAll("[data-auth-alert]").forEach(function (el) {
          el.style.display = "none";
        });
      }
    }

    tabs.forEach(function (t) {
      t.addEventListener("click", function () { setMode(t.getAttribute("data-mode"), true); });
    });

    form.addEventListener("keydown", function (event) {
      var target = event.target;
      var credentialField = target && (target.name === "email" || target.name === "password");
      if (event.key !== "Enter" || event.isComposing || modeInput.value !== "login" || !credentialField) {
        return;
      }
      event.preventDefault();
      if (typeof form.requestSubmit === "function") {
        form.requestSubmit(submitBtn);
      } else if (submitBtn) {
        submitBtn.click();
      }
    });


    setMode(modeInput.value || "login");
  }

  /* ----------------------------------------------------- available rides */
  var CHIP_ACTIVE = ["bg-primary", "text-primary-foreground"];
  var CHIP_INACTIVE = ["bg-secondary", "hover:bg-secondary/70"];

  function initAvailableRides() {
    var grid = document.querySelector("[data-rides-grid]");
    if (!grid) return;

    var search = document.querySelector("[data-rides-search]");
    var chips = document.querySelectorAll("[data-sort]");
    var count = document.querySelector("[data-rides-count]");
    var empty = document.querySelector("[data-rides-empty]");
    var applyBtn = document.querySelector("[data-rides-apply]");
    var form = document.querySelector("[data-rides-filters]");
    var departure = form ? form.querySelector("[name='departure']") : null;
    var destination = form ? form.querySelector("[name='destination']") : null;
    var cards = Array.prototype.slice.call(grid.querySelectorAll("[data-ride]"));
    var recommendedOrder = cards.slice();
    var fields = { q: search, departure: departure, destination: destination };

    // The server filters on these too, so arriving with them in the URL renders a
    // partial list that client-side filtering can never widen again. Reload once
    // to the bare URL for the full set, carrying the values in the hash where the
    // server cannot act on them, then restore them into the boxes below.
    var params = new URLSearchParams(window.location.search);
    if (Object.keys(fields).some(function (k) { return params.get(k); })) {
      var carried = new URLSearchParams();
      Object.keys(fields).forEach(function (k) {
        if (params.get(k)) carried.set(k, params.get(k));
        params.delete(k);
      });
      var rest = params.toString();
      window.location.replace(window.location.pathname
        + (rest ? "?" + rest : "") + "#" + carried.toString());
      return;
    }

    if (window.location.hash.length > 1) {
      var restored = new URLSearchParams(window.location.hash.slice(1));
      Object.keys(fields).forEach(function (k) {
        if (fields[k] && restored.get(k)) fields[k].value = restored.get(k);
      });
    }

    // Initial sort = the chip the server rendered as active (bg-primary)
    var currentSort = "Departure";
    chips.forEach(function (c) {
      if (c.classList.contains("bg-primary")) currentSort = c.getAttribute("data-sort");
    });

    function setSort(value) {
      currentSort = value;
      chips.forEach(function (c) {
        var active = c.getAttribute("data-sort") === value;
        swapClasses(c, active ? CHIP_INACTIVE : CHIP_ACTIVE, active ? CHIP_ACTIVE : CHIP_INACTIVE);
      });
    }

    var sorters = {
      "Recommended": function () { return 0; },
      "Departure": function (a, b) { return str(a, "depart").localeCompare(str(b, "depart")); },
      "Price": function (a, b) { return num(a, "price") - num(b, "price"); },
      "Eco-Score": function (a, b) { return num(b, "eco") - num(a, "eco"); },
      "Rating": function (a, b) { return num(b, "rating") - num(a, "rating"); }
    };

    function num(card, key) { return parseFloat(card.getAttribute("data-" + key)) || 0; }
    function str(card, key) { return card.getAttribute("data-" + key) || ""; }

    function val(input) { return (input ? input.value : "").trim().toLowerCase(); }

    function apply() {
      var q = val(search);
      var from = val(departure);
      var to = val(destination);
      var visible = 0;

      var ordered = currentSort === "Recommended"
    ? recommendedOrder.slice()
    : cards.slice().sort(sorters[currentSort] || sorters.Departure);
      ordered.forEach(function (card) {
        var match = str(card, "search").indexOf(q) !== -1
          && str(card, "from").indexOf(from) !== -1
          && str(card, "to").indexOf(to) !== -1;
        card.style.display = match ? "" : "none";
        if (match) visible++;
        grid.appendChild(card); // re-order in DOM
      });

      if (count) count.textContent = visible;
      if (empty) empty.style.display = visible === 0 ? "" : "none";
    }

    // Keep the hash on the boxes so a reload or a shared link reproduces what is
    // on screen. Emptied boxes drop out entirely, so clearing every filter gets
    // the bare URL back instead of resurrecting the values on the next load.
    function syncHash() {
      var current = new URLSearchParams();
      Object.keys(fields).forEach(function (k) {
        var v = fields[k] ? fields[k].value.trim() : "";
        if (v) current.set(k, v);
      });
      var hash = current.toString();
      history.replaceState(null, "", window.location.pathname
        + window.location.search + (hash ? "#" + hash : ""));
    }

    // All three boxes filter live, so the Apply button has nothing left to do and
    // submitting would only cost a round trip. Departure/destination are <select>
    // boxes, which fire "change" rather than "input" in some browsers, so listen
    // for both.
    Object.keys(fields).forEach(function (k) {
      if (!fields[k]) return;
      fields[k].addEventListener("input", function () {
        apply();
        syncHash();
      });
      fields[k].addEventListener("change", function () {
        apply();
        syncHash();
      });
    });
    if (applyBtn) applyBtn.style.display = "none";
    if (form) form.addEventListener("submit", function (e) { e.preventDefault(); });

    chips.forEach(function (chip) {
      // Sorting is client-side now, so they are not submit buttons any more.
      chip.type = "button";
      chip.addEventListener("click", function () {
        setSort(chip.getAttribute("data-sort"));
        apply();
      });
    });

    setSort(currentSort);
    apply();
  }

  /* --------------------------------------------------------- create ride */
  function initCreateRide() {
    var form = document.querySelector("[data-create-form]");
    if (!form) return;

    var els = {
      from: form.querySelector("[name='from']"),
      to: form.querySelector("[name='to']"),
      date: form.querySelector("[name='date']"),
      time: form.querySelector("[name='time']"),
      seats: form.querySelector("[name='seats']"),
      price: form.querySelector("[name='price']")
    };

    var out = {
      route: document.querySelector("[data-preview-route]"),
      when: document.querySelector("[data-preview-when]"),
      seats: document.querySelector("[data-preview-seats]"),
      seatsLabel: document.querySelector("[data-seats-label]"),
      priceLabel: document.querySelector("[data-price-label]"),
      points: document.querySelector("[data-est-points]"),
      eco: document.querySelector("[data-est-eco]"),
      cost: document.querySelector("[data-est-cost]")
    };

    function update() {
      var seats = parseInt(els.seats.value, 10) || 0;
      var price = parseInt(els.price.value, 10) || 0;

      if (out.route) out.route.textContent = els.from.value + " → " + els.to.value;
      if (out.when) out.when.textContent = els.date.value + " at " + els.time.value;
      if (out.seats) out.seats.textContent = seats + (seats === 1 ? " seat" : " seats");
      if (out.seatsLabel) out.seatsLabel.textContent = seats;
      if (out.priceLabel) out.priceLabel.textContent = "$" + price;

      if (out.points) out.points.textContent = "+" + (seats * 8 + 5);
      if (out.eco) out.eco.textContent = Math.min(95, 55 + seats * 8);
      if (out.cost) out.cost.textContent = "$" + price * seats;
    }

    Object.keys(els).forEach(function (k) {
      if (!els[k]) return;
      els[k].addEventListener("input", update);
      els[k].addEventListener("change", update);
    });
    update();
  }
  /* ------------------------------------------- dashboard external data */
  function initExternalDashboardData() {
    var weatherSlot = document.querySelector("[data-dashboard-weather]");
    var transitSlot = document.querySelector("[data-dashboard-transit]");

    if (weatherSlot) {
      weatherSlot.__loadingMarkup = weatherSlot.innerHTML;
      loadWeather(weatherSlot);
    }
    if (transitSlot) {
      transitSlot.__loadingMarkup = transitSlot.innerHTML;
      loadTransit(transitSlot);
    }
  }

  function fetchJsonWithTimeout(url, timeoutMs) {
    var controller = new AbortController();
    var timer = window.setTimeout(function () { controller.abort(); }, timeoutMs);

    return fetch(url, {
      method: "GET",
      headers: { "Accept": "application/json" },
      cache: "no-store",
      signal: controller.signal
    }).then(function (response) {
      if (!response.ok) throw new Error("HTTP " + response.status);
      return response.json();
    }).finally(function () {
      window.clearTimeout(timer);
    });
  }

  function resetExternalSlot(slot) {
    slot.setAttribute("aria-busy", "true");
    if (slot.__loadingMarkup) slot.innerHTML = slot.__loadingMarkup;
  }

  function loadWeather(slot) {
    resetExternalSlot(slot);
    fetchJsonWithTimeout("/api/dashboard/weather", 5500)
      .then(function (payload) {
        if (!payload || !payload.available || !payload.weather) {
          throw new Error("weather unavailable");
        }
        renderWeather(slot, payload.weather);
      })
      .catch(function () {
        renderExternalError(slot, "Weather is temporarily unavailable.", function () {
          loadWeather(slot);
        });
      });
  }

  function renderWeather(slot, weather) {
    slot.replaceChildren();
    slot.setAttribute("aria-busy", "false");

    var variant = slot.getAttribute("data-weather-variant");
    if (variant === "driver") {
      var list = createElement("div", "external-weather-driver");
      list.appendChild(weatherStat("Temperature", formatTemperature(weather.temperature)));
      list.appendChild(weatherStat("Conditions", weather.condition || "Unknown"));
      list.appendChild(weatherStat("Wind", formatWind(weather)));
      slot.appendChild(list);
    } else {
      var row = createElement("div", "external-weather-rider");
      row.appendChild(createElement("div", "external-weather-temperature",
        formatTemperature(weather.temperature)));
      var meta = createElement("p", "external-weather-meta");
      meta.appendChild(document.createTextNode(weather.condition || "Unknown"));
      meta.appendChild(document.createElement("br"));
      meta.appendChild(document.createTextNode("Wind " + formatWind(weather)));
      row.appendChild(meta);
      slot.appendChild(row);
    }
    slot.appendChild(createElement("p", "external-data-freshness", "Updated recently"));
  }

  function weatherStat(label, value) {
    var row = createElement("div", "external-weather-stat");
    row.appendChild(createElement("span", "external-weather-label", label));
    row.appendChild(createElement("span", "external-weather-value", value));
    return row;
  }

  function formatTemperature(value) {
    var number = Number(value);
    return (Number.isFinite(number) ? Math.round(number) : "—") + "°C";
  }

  function formatWind(weather) {
    var speed = Number(weather.windSpeed);
    var value = Number.isFinite(speed) ? Math.round(speed) : "—";
    return value + " km/h " + (weather.windDirection || "");
  }

  function loadTransit(slot) {
    resetExternalSlot(slot);
    fetchJsonWithTimeout("/api/dashboard/transit", 5500)
      .then(function (transit) {
        if (!transit || (transit.apiAvailable !== true && transit.alertsAvailable !== true)) {
          throw new Error("transit unavailable");
        }
        renderTransit(slot, transit);
      })
      .catch(function () {
        renderExternalError(slot, "Transit information is temporarily unavailable.", function () {
          loadTransit(slot);
        });
      });
  }

  function renderTransit(slot, transit) {
    slot.replaceChildren();
    slot.setAttribute("aria-busy", "false");

    var campuses = Array.isArray(transit.campuses) ? transit.campuses : [];
    if (transit.apiAvailable !== true) {
      slot.appendChild(createElement("p", "external-alerts-unavailable",
        "Live bus arrivals are temporarily unavailable."));
    } else if (campuses.length === 0) {
      slot.appendChild(createElement("p", "external-empty-state",
        "No buses are due at the campus stops right now."));
    } else {
      campuses.forEach(function (campus) {
        var group = createElement("div", "external-campus");
        group.appendChild(createElement("p", "external-campus-title", campus.campus || "Campus"));

        var arrivals = Array.isArray(campus.arrivals) ? campus.arrivals : [];
        if (arrivals.length === 0) {
          group.appendChild(createElement("p", "external-campus-empty", "No buses due right now."));
        } else {
          var buses = createElement("div", "external-bus-list");
          arrivals.forEach(function (bus) { buses.appendChild(busRow(bus)); });
          group.appendChild(buses);
        }
        slot.appendChild(group);
      });
    }

    renderTransitAlerts(slot, transit);
    slot.appendChild(createElement("p", "external-data-freshness", "Live data · updated recently"));
  }

  function renderTransitAlerts(slot, transit) {
    if (transit.alertsAvailable !== true) {
      slot.appendChild(createElement("p", "external-alerts-unavailable",
        "Service alerts are temporarily unavailable."));
      return;
    }

    var alerts = Array.isArray(transit.alerts) ? transit.alerts : [];
    if (alerts.length === 0) return;

    var section = createElement("div", "external-alerts");
    section.appendChild(createElement("p", "external-alerts-title", "Service alerts"));
    alerts.slice(0, 3).forEach(function (alert) {
      var item = createElement("div", "external-alert-item");
      item.appendChild(createElement("p", "external-alert-heading", alert.title || "Transit update"));
      if (alert.description) {
        item.appendChild(createElement("p", "external-alert-description", alert.description));
      }
      section.appendChild(item);
    });
    slot.appendChild(section);
  }

  function busRow(bus) {
    var row = createElement("div", "external-bus-row");
    var left = createElement("div", "external-bus-main");
    left.appendChild(createElement("span", "external-route-badge", bus.routeNo || "—"));
    left.appendChild(createElement("span", "external-bus-destination", bus.destination || ""));

    var time = createElement("div", "external-bus-time");
    if (bus.expectedTime) {
      time.appendChild(createElement("span", "external-bus-clock", bus.expectedTime));
    }
    var minutes = Number(bus.minutesUntil);
    time.appendChild(createElement("span", "external-bus-countdown",
      Number.isFinite(minutes) && minutes <= 0 ? "Due now" : "in " + Math.max(0, minutes || 0) + " min"));

    row.appendChild(left);
    row.appendChild(time);
    return row;
  }

  function renderExternalError(slot, message, retry) {
    slot.replaceChildren();
    slot.setAttribute("aria-busy", "false");

    var box = createElement("div", "external-data-error");
    var copy = createElement("div", "external-data-error-copy");
    copy.appendChild(createElement("span", "external-data-status-dot"));
    copy.appendChild(createElement("span", "", message));

    var button = createElement("button", "external-retry-button", "Try again");
    button.type = "button";
    button.addEventListener("click", retry);

    box.appendChild(copy);
    box.appendChild(button);
    slot.appendChild(box);
  }

  function createElement(tag, className, text) {
    var element = document.createElement(tag);
    if (className) element.className = className;
    if (text !== undefined) element.textContent = text;
    return element;
  }

})();
