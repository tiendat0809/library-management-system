package poly.library.util;


public final class Validator {
    private Validator(){}
    public static void require(boolean cond, String message){ if(!cond) throw new IllegalArgumentException(message); }
    public static boolean notBlank(String s){ return s!=null && !s.isBlank(); }
    public static void requireNotBlank(String s, String field){ require(notBlank(s), field+" không được trống"); }
}