package com.example.evaluatoroptimizer.agent.util;

import com.example.evaluatoroptimizer.agent.Tool;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.agent.util
 * @Project：SpringAiGraph
 * @name：MethodUtils
 * @Date：2026/6/14 14:15
 * @Filename：MethodUtils
 * @Description:
 * @Version: 1.0
 */


// ... 其他导入

public class MethodUtils {

    // 缓存已获取的 Javadoc，避免重复请求
    private static final Map<String, String> JAVADOC_CACHE = new ConcurrentHashMap<>();
    static ConcurrentHashMap<String, String> methodMap;

    static {
        // ✅ 优化：静态初始化失败不抛出异常，用空Map兜底
        try {
            methodMap = fetchMathMethodJavadoc();
        } catch (Exception e) {
            System.err.println("预加载 Math 类 Javadoc 失败: " + e.getMessage());
            methodMap = new ConcurrentHashMap<>();
        }
    }

    // ✅ 补全：预加载 Math 类所有方法的 Javadoc
    // =====================================================
    private static ConcurrentHashMap<String, String> fetchMathMethodJavadoc() {
        ConcurrentHashMap<String, String> map = new ConcurrentHashMap<>();

        // 手动预置 Math 类常用方法的文档
        map.put("Math.abs", "计算绝对值：返回参数的绝对值，适用于int、long、float、double类型");
        map.put("Math.sqrt", "计算平方根：返回参数的平方根值");
        map.put("Math.pow", "计算幂运算：返回第一个参数的第二个参数次幂");
        map.put("Math.max", "求最大值：返回两个参数中的较大值");
        map.put("Math.min", "求最小值：返回两个参数中的较小值");
        map.put("Math.round", "四舍五入：返回最接近参数的long或int值");
        map.put("Math.floor", "向下取整：返回小于等于参数的最大整数");
        map.put("Math.ceil", "向上取整：返回大于等于参数的最小整数");
        map.put("Math.random", "生成随机数：返回0.0到1.0之间的随机double值");
        map.put("Math.sin", "正弦函数：返回参数的正弦值");
        map.put("Math.cos", "余弦函数：返回参数的余弦值");
        map.put("Math.tan", "正切函数：返回参数的正切值");
        map.put("Math.log", "自然对数：返回参数的自然对数值");
        map.put("Math.log10", "常用对数：返回参数的以10为底的对数值");
        map.put("Math.exp", "指数函数：返回e的参数次幂");

        return map;
    }

    // ✅ 补全：获取方法 Javadoc
    // =====================================================
    private static String getMethodJavadoc(Method method) {
        String methodKey = method.getDeclaringClass().getSimpleName() + "." + method.getName();

        // 1. 先查全局缓存
        return JAVADOC_CACHE.computeIfAbsent(methodKey, key -> {
            // 2. 再查 Math 类预加载的缓存
            if (methodMap != null && methodMap.containsKey(key)) {
                return methodMap.get(key);
            }
            // 3. 都没有返回空
            return "";
        });
    }

    /**
     * 将 Java 方法转换为 LangChain 工具
     * @param method 要转换的 Java 方法
     * @return 转换后的 Tool 对象，如果转换失败则返回 null
     */
    public static Tool convertMethodToTool(Method method) {
        if (method == null) {
            return null;
        }

        try {
            // 获取方法名称和参数信息
            String methodName = method.getName();
            Class<?>[] paramTypes = method.getParameterTypes();

            // =====================================================
            // ✅ 关键：生成唯一的工具名称，解决重载重名
            // =====================================================
            String uniqueToolName = generateUniqueToolName(methodName, paramTypes);
            // 获取方法 Javadoc 描述 - 尝试不同来源
            String javadoc = getMethodJavadoc(method);

            // 创建方法描述
            StringBuilder description = new StringBuilder();

            if (javadoc != null && !javadoc.isEmpty()) {
                // 使用获取的 Javadoc
                description.append(javadoc);
            } else {
                // 如果无法获取 Javadoc，创建基本描述
                description.append(methodName).append(": ");
                description.append("一个接受 ");

                if (paramTypes.length == 0) {
                    description.append("无参数");
                } else {
                    for (int i = 0; i < paramTypes.length; i++) {
                        if (i > 0) {
                            description.append(", ");
                        }
                        description.append(getEnglishTypeName(paramTypes[i]));
                    }
                }
            }

            // 添加参数类型信息作为补充
            description.append(". 参数类型: ");
            if (paramTypes.length == 0) {
                description.append("无");
            } else {
                for (int i = 0; i < paramTypes.length; i++) {
                    if (i > 0) {
                        description.append(", ");
                    }
                    description.append(paramTypes[i].getSimpleName());
                }
            }

            // 添加返回类型信息
            description.append(", 返回类型: ").append(method.getReturnType().getSimpleName());

            // 创建工具对象
            return new Tool(uniqueToolName, methodName, description.toString(), args -> {
                try {
                    // 确保参数数量匹配
                    if (args.length != paramTypes.length) {
                        throw new IllegalArgumentException(
                                "期望 " + paramTypes.length + " 个参数，实际得到 " + args.length);
                    }

                    // 执行方法
                    return method.invoke(null, args);
                } catch (Exception e) {
                    throw new RuntimeException("调用方法出错: " + uniqueToolName, e);
                }
            }, method.getParameterTypes());

        } catch (Exception e) {
            return null;
        }
    }


    // =====================================================
    // ✅ 补全：获取类型的英文名称
    // =====================================================
    private static String getEnglishTypeName(Class<?> type) {
        if (type == int.class || type == Integer.class) {
            return "integer";
        } else if (type == long.class || type == Long.class) {
            return "long integer";
        } else if (type == double.class || type == Double.class) {
            return "double number";
        } else if (type == float.class || type == Float.class) {
            return "float number";
        } else if (type == boolean.class || type == Boolean.class) {
            return "boolean";
        } else if (type == String.class) {
            return "string";
        } else {
            return type.getSimpleName().toLowerCase();
        }
    }

    // =====================================================
    // ✅ 新增：生成唯一的工具名称
    // =====================================================
    private static String generateUniqueToolName(String methodName, Class<?>[] paramTypes) {
        // 无参数直接返回原方法名
        if (paramTypes.length == 0) {
            return methodName;
        }

        // 有参数：方法名_第一个参数类型
        // 例如: max(int,int) → max_int
        //       max(double,double) → max_double
        String paramSuffix = paramTypes[0].getSimpleName().toLowerCase();
        return methodName + "_" + paramSuffix;
    }

}