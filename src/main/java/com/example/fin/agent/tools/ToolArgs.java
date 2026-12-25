package com.example.fin.agent.tools;


// 定义一个工具参数类，用来解析工具的参数
//解析的是工具类接收到的参数字符串execute(Map<String, Object> args)，将其解析成map格式
//map中key是参数名，value是参数值
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ToolArgs {

    // 私有构造函数，防止外部实例化，不允许外部创建对象
    private ToolArgs() {
    }

    //这个是根据一个key参数名获取参数值
    public static String str(Map<String, Object> args, String key) {
        Object v = args.get(key);
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? null : s;
    }

    //这个是根据一个key参数名获取参数值，同时将参数值转换为int类型（使用到了BigDecimal类转换，因为数字可能是字符串格式）
    //如果参数值为空，返回默认值def
    public static int intArg(Map<String, Object> args, String key, int def) {
        String s = str(args, key);
        return s == null ? def : new BigDecimal(s).intValue();
    }

    //类似于intArg方法，不过返回long类型
    public static Long longArg(Map<String, Object> args, String key) {
        String s = str(args, key);
        return s == null ? null : new BigDecimal(s).longValue();
    }

    //返回BigDecimal类型，专门用来计算金额，避免精度损失
    //但它在除了计算金额外，其他场景下，又慢、又重、又麻烦，甚至会让数据库报错
    public static BigDecimal decimalArg(Map<String, Object> args, String key) {
        String s = str(args, key);
        return s == null ? null : new BigDecimal(s);
    }

    //转为标准日期格式
    public static LocalDate dateArg(Map<String, Object> args, String key) {
        String s = str(args, key);
        return s == null ? null : LocalDate.parse(s);
    }

    //根据key获取参数值，但是规定参数只能定义的allowed中的一个值
    public static String enumArg(Map<String, Object> args,
                                 String key,
                                 String defaultValue,
                                 Set<String> allowed) {
        String s = str(args, key);
        if (s == null) return defaultValue;

        s = s.toUpperCase(Locale.ROOT);
        if (!allowed.contains(s)) {
            throw new IllegalArgumentException(key + " 只支持 " + allowed);
        }
        return s;
    }

    //控制一个数在指定范围内，超出范围就返回边界值
    public static int clamp(int value, int min, int max) {
        return Math.min(Math.max(value, min), max);
    }
}
