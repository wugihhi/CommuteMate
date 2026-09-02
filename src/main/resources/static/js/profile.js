document.addEventListener("DOMContentLoaded", () => {
  // Server-side validation returns the profile page at the POST URL. Move the
  // viewport to the failed section and focus the first invalid control so the
  // member sees the problem immediately instead of being dropped at page top.
  const errorSection = document.querySelector('[data-profile-error="true"]');
  if (errorSection) {
    requestAnimationFrame(() => {
      const firstInvalid = errorSection.querySelector('[aria-invalid="true"]');
      const errorSummary = errorSection.querySelector("[data-profile-error-summary]");
      const target = firstInvalid || errorSummary || errorSection;
      target.scrollIntoView({ block: "center", behavior: "auto" });

      if (firstInvalid) {
        firstInvalid.focus({ preventScroll: true });
      } else if (errorSummary) {
        errorSummary.focus({ preventScroll: true });
      }
    });
  }

  document.querySelectorAll("[data-password-toggle]").forEach((button) => {
    button.addEventListener("click", () => {
      const input = document.getElementById(button.dataset.passwordToggle);
      if (!input) return;
      const show = input.type === "password";
      input.type = show ? "text" : "password";
      button.textContent = show ? "Hide" : "Show";
      button.setAttribute("aria-label", `${show ? "Hide" : "Show"} password`);
    });
  });

  const password = document.querySelector("[data-new-password]");
  if (password) {
    const updateRules = () => {
      const value = password.value;
      setRule("length", value.length >= 8);
      setRule("mixed", /[A-Za-z]/.test(value) && /\d/.test(value));
    };
    password.addEventListener("input", updateRules);
    updateRules();
  }

  const avatarInput = document.querySelector("[data-avatar-input]");
  const avatarSubmit = document.querySelector("[data-avatar-submit]");
  const localPreview = document.querySelector("[data-avatar-local-preview]");
  const serverPreview = document.querySelector("[data-avatar-preview]");
  const fallback = document.querySelector("[data-avatar-fallback]");
  let avatarPreviewUrl = null;
  if (avatarInput && avatarSubmit) {
    avatarInput.addEventListener("change", () => {
      const file = avatarInput.files && avatarInput.files[0];
      if (!file) {
        avatarSubmit.classList.add("hidden");
        if (avatarPreviewUrl) {
          URL.revokeObjectURL(avatarPreviewUrl);
          avatarPreviewUrl = null;
        }
        return;
      }
      avatarSubmit.classList.remove("hidden");
      if (localPreview) {
        if (avatarPreviewUrl) URL.revokeObjectURL(avatarPreviewUrl);
        avatarPreviewUrl = URL.createObjectURL(file);
        localPreview.src = avatarPreviewUrl;
        localPreview.classList.remove("hidden");
        if (serverPreview) serverPreview.classList.add("hidden");
        if (fallback) fallback.classList.add("hidden");
      }
    });
  }

  window.addEventListener("pagehide", () => {
    if (avatarPreviewUrl) {
      URL.revokeObjectURL(avatarPreviewUrl);
      avatarPreviewUrl = null;
    }
  });

  function setRule(name, passed) {
    const rule = document.querySelector(`[data-password-rule="${name}"]`);
    if (!rule) return;
    rule.classList.toggle("text-emerald-700", passed);
    rule.classList.toggle("font-medium", passed);
    const dot = rule.querySelector("span");
    if (dot) {
      dot.classList.toggle("bg-emerald-500", passed);
      dot.classList.toggle("bg-muted-foreground/50", !passed);
    }
  }


  const ridesToggle = document.querySelector("[data-rides-toggle]");
  if (ridesToggle) {
    const extras = Array.from(document.querySelectorAll('[data-completed-ride-extra="true"]'));
    ridesToggle.addEventListener("click", () => {
      const expanding = extras.some((item) => item.classList.contains("hidden"));
      extras.forEach((item) => item.classList.toggle("hidden", !expanding));
      ridesToggle.textContent = expanding ? "Show fewer rides" : "Show all completed rides";
    });
  }
});
