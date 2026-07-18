package hr.fer.helpster.constant;

import java.util.Set;

public class HelpsterConstants {

    // ---- System User ----
    /** Technical user used as the creator of automatically generated content (e.g. auto-assign articles). */
    public static final long SYSTEM_USER_ID = -100000L;

    // ---- Ticket Statuses ----
    public static final long STATUS_NEW_TICKET = 1L;
    public static final long STATUS_IN_ANALYSIS = 2L;
    public static final long STATUS_IN_DEVELOPMENT = 3L;
    public static final long STATUS_ADDITIONAL_INFO_REQUIRED = 4L;
    public static final long STATUS_ANSWERED = 5L;
    public static final long STATUS_CANCELLED = 6L;
    public static final long STATUS_CLOSED = 7L;

    // ---- Article Types ----
    public static final long ARTICLE_NEW_TICKET = 1L;
    public static final long ARTICLE_AGENT_CHANGE = 2L;
    public static final long ARTICLE_INFORMATION_CHANGE = 3L;
    public static final long ARTICLE_DEVELOPMENT = 4L;
    public static final long ARTICLE_ADDITIONAL_INFO_DRAFT = 5L;
    public static final long ARTICLE_ADDITIONAL_INFO = 6L;
    public static final long ARTICLE_INTERNAL_NOTE = 7L;
    public static final long ARTICLE_PUBLIC_NOTE = 8L;
    public static final long ARTICLE_ANSWER_DRAFT = 9L;
    public static final long ARTICLE_ANSWER = 10L;
    public static final long ARTICLE_WORKLOG = 11L;

    // ---- User Functions ----
    public static final long FUNCTION_CREATE_TICKET = 4L;
    public static final long FUNCTION_SUPPLEMENT_TICKET = 5L;
    public static final long FUNCTION_TICKET_LIST = 6L;
    public static final long FUNCTION_TICKET_OVERVIEW = 7L;
    public static final long FUNCTION_CHANGE_TICKET_FIELDS = 8L;
    public static final long FUNCTION_ASSIGN_AGENT = 9L;
    public static final long FUNCTION_ADD_NOTE = 10L;
    public static final long FUNCTION_SEND_TO_DEVELOPMENT = 11L;
    public static final long FUNCTION_ANSWER_TICKET = 12L;
    public static final long FUNCTION_ADD_WORKLOG = 13L;
    public static final long FUNCTION_PRINT_TICKET = 14L;
    public static final long FUNCTION_AUTO_ASSIGN_ENABLED = 15L;
    public static final long FUNCTION_SEARCH = 16L;
    public static final long FUNCTION_PROJECT_ADMIN = 17L;
    public static final long FUNCTION_VIEW_PROJECT = 18L;
    public static final long FUNCTION_FIELD_VALUE_ADMIN = 19L;
    public static final long FUNCTION_TEMPLATE_ADMIN = 20L;
    public static final long FUNCTION_USER_ADMIN = 21L;
    public static final long FUNCTION_MY_STATISTICS = 22L;
    public static final long FUNCTION_PROJECT_STATISTICS = 23L;
    public static final long FUNCTION_TICKET_REGISTER_REPORT = 24L;
    public static final long FUNCTION_AGENT_WORKLOAD_REPORT = 25L;

    // ---- Email Templates ----
    public static final long EMAIL_TEMPLATE_NEW_TICKET = 1L;
    public static final long EMAIL_TEMPLATE_NEW_TICKET_AGENT = 2L;
    public static final long EMAIL_TEMPLATE_SUPPLEMENT = 3L;
    public static final long EMAIL_TEMPLATE_ANSWER = 4L;

    /** Visible to regular users; considered "live". */
    public static final int STATUS_ACTIVE = 1;
    /** Hidden from regular list; still visible to admins. */
    public static final int STATUS_INACTIVE = 2;
    /** Soft-deleted; hidden from all listings. */
    public static final int STATUS_DELETED = 0;

    public static final Set<Long> DRAFT_ARTICLE_TYPES = Set.of(
            HelpsterConstants.ARTICLE_ADDITIONAL_INFO_DRAFT,
            HelpsterConstants.ARTICLE_ANSWER_DRAFT
    );

    public static final Set<Long> AGENT_ONLY_ARTICLE_TYPES = Set.of(
            HelpsterConstants.ARTICLE_AGENT_CHANGE,
            HelpsterConstants.ARTICLE_DEVELOPMENT,
            HelpsterConstants.ARTICLE_ANSWER_DRAFT,
            HelpsterConstants.ARTICLE_WORKLOG,
            HelpsterConstants.ARTICLE_INTERNAL_NOTE
    );
}
