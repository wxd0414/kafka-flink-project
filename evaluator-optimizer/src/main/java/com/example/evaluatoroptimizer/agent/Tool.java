package com.example.evaluatoroptimizer.agent;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.agent
 * @Project：SpringAiGraph
 * @name：Tool
 * @Date：2026/6/14 14:01
 * @Filename：Tool
 * @Description:
 * @Version: 1.0
 */
import java.util.function.Function;

/**
 * 表示可以被调用的工具
 */

public class Tool {

    private String name;

    private String description;

    private Function<Object[], Object> function;

    private Class<?>[] parameterTypes;

    private String originalMethodName; // ✅ 新增：实际Java方法名：max（给findMethod用的）

    public String getOriginalMethodName() {
        return originalMethodName;
    }

    public void setOriginalMethodName(String originalMethodName) {
        this.originalMethodName = originalMethodName;
    }


    public Tool(String name,String originalMethodName, String description, Function<Object[], Object> function, Class<?>[] parameterTypes) {
        this.name = name;
        this.description = description;
        this.function = function;
        this.parameterTypes = parameterTypes;
        this.originalMethodName = originalMethodName;
    }

    public Object execute(Object... args) {
        return function.apply(args);
    }

    // Getters and Setters
    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Class<?>[] getParameterTypes() {
        return parameterTypes;
    }

    public void setParameterTypes(Class<?>[] parameterTypes) {
        this.parameterTypes = parameterTypes;
    }

    @Override
    public String toString() {
        return "Tool{name='" + name + "', description='" + description + "'}";
    }
}