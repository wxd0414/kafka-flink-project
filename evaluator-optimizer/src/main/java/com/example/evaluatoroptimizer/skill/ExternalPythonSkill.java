package com.example.evaluatoroptimizer.skill;

import com.alibaba.fastjson.JSON;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.skill
 * @Project：SpringAiGraph
 * @name：ExternalPythonSkill
 * @Date：2026/6/15 11:53
 * @Filename：ExternalPythonSkill
 * @Description:
 * @Version: 1.0
 */

@Component
public class ExternalPythonSkill {
    private static final Logger logger = LoggerFactory.getLogger(ExternalPythonSkill.class);

    // 脚本路径
    private static final String PYTHON_SCRIPT_PATH = "src/main/resources/skills/python_skill/text_tool.py";
    // python环境命令，windows是python，mac/linux是python3
    private static final String PYTHON_CMD = "python3";

    /**
     * 调用外部Python脚本：文本转大写
     */
    @Tool(description = "调用外部Python脚本，将文本转为大写")
    public String textToUpperPy(
            @ToolParam(description = "原始文本") String content
    ) {
        Map<String, Object> param = new HashMap<>();
        param.put("action", "upper");
        param.put("content", content);
        // 调用脚本
        String resultJson = runPythonScript(JSON.toJSONString(param));
        return parseResult(resultJson);
    }

    /**
     * 调用外部Python脚本：截取前N字符
     */
    @Tool(description = "调用外部Python脚本，截取文本前N位")
    public String subTextPy(
            @ToolParam(description = "原始文本") String content,
            @ToolParam(description = "截取长度") Integer length
    ) {
        Map<String, Object> param = new HashMap<>();
        param.put("action", "sub");
        param.put("content", content);
        param.put("length", length);
        String resultJson = runPythonScript(JSON.toJSONString(param));
        return parseResult(resultJson);
    }

    /**
     * 核心：ProcessBuilder执行python脚本
     */
    private String runPythonScript(String jsonArgs) {
        Process process = null;
        try {
            File scriptFile = new File(PYTHON_SCRIPT_PATH);
            if (!scriptFile.exists()) {
                return "{\"code\":-1,\"msg\":\"脚本不存在\"}";
            }

            // 构造命令：python3 脚本路径 入参json
            ProcessBuilder pb = new ProcessBuilder(
                    PYTHON_CMD,
                    PYTHON_SCRIPT_PATH,
                    jsonArgs
            );
            // 合并错误流到标准输出，方便统一读取
            pb.redirectErrorStream(true);
            process = pb.start();

            // 读取输出
            StringBuilder stdout = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))
            ) {
                String line;
                while ((line = br.readLine()) != null) {
                    stdout.append(line);
                }
            }

            // 等待进程执行完成，设置超时防止卡死
            process.waitFor();
            logger.info("python脚本执行完成，exitCode:{}", process.exitValue());
            return stdout.toString();

        } catch (Exception e) {
            logger.error("调用python脚本异常", e);
            return "{\"code\":-1,\"msg\":\"调用脚本异常:" + e.getMessage() + "\"}";
        } finally {
            // 强制销毁进程，防止残留
            if (process != null) {
                process.destroy();
            }
        }
    }

    /**
     * 解析python返回的json
     */
    private String parseResult(String json) {
        try {
            Map<String, Object> map = JSON.parseObject(json);
            int code = Integer.parseInt(map.get("code").toString());
            if (code == 0) {
                return map.get("data").toString();
            } else {
                return "脚本执行失败：" + map.get("msg");
            }
        } catch (Exception e) {
            logger.error("解析脚本返回失败", e);
            return "解析结果异常";
        }
    }
}
