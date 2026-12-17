package com.ruoyi.contest.tenant;

/** 当前请求的学校租户上下文；缺省学校ID 1用于兼容既有单校数据 */
public final class SchoolContext {
    private static final ThreadLocal<Long> SCHOOL_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> SCHOOL_CODE = new ThreadLocal<>();
    private static final ThreadLocal<Long> CONTEST_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> CONTEST_CODE = new ThreadLocal<>();
    private SchoolContext() {}

    public static Long getSchoolId() { Long id = SCHOOL_ID.get(); return id == null ? 1L : id; }
    public static String getSchoolCode() { String code = SCHOOL_CODE.get(); return code == null ? "default" : code; }
    public static Long getContestId() { Long id = CONTEST_ID.get(); return id == null ? 1L : id; }
    public static String getContestCode() { String code = CONTEST_CODE.get(); return code == null ? "default" : code; }
    public static void set(Long schoolId, String schoolCode, Long contestId, String contestCode) {
        SCHOOL_ID.set(schoolId); SCHOOL_CODE.set(schoolCode); CONTEST_ID.set(contestId); CONTEST_CODE.set(contestCode);
    }
    public static void clear() { SCHOOL_ID.remove(); SCHOOL_CODE.remove(); CONTEST_ID.remove(); CONTEST_CODE.remove(); }
}
