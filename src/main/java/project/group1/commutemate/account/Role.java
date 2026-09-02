package project.group1.commutemate.account;

/**
 * Account capability level.
 *
 * <p>Every CommuteMate member is a rider. {@link #DRIVER} is an upgrade that
 * adds driver capabilities without removing rider capabilities. Keeping the
 * existing enum column preserves compatibility with deployed data while the
 * application exposes both Spring Security authorities to upgraded members.</p>
 */
public enum Role {
    DRIVER,
    RIDER;

    /** Lower-case capability label used in compact UI contexts. */
    public String label() {
        return name().toLowerCase();
    }
}
