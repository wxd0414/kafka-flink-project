package com.example.evaluatoroptimizer.skill;

import com.alibaba.fastjson.JSON;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.skill
 * @Project：SpringAiGraph
 * @name：PythonScriptSkill
 * @Date：2026/6/15 12:22
 * @Filename：PythonScriptSkill
 * @Description:
 * @Version: 1.0
 */

@Component
public class PythonScriptSkill {

    private static final Logger logger = LoggerFactory.getLogger(PythonScriptSkill.class);

    private static final String PYTHON_SCRIPT = "src/main/resources/skills/python_skill/text_tool.py";
    private static final String SCRIPT_CLASSPATH = "skills/python_skill/text_tool.py";
    private static final String PY_CMD = "python";

    @Tool(name = "batch_upper", description = "调用Python脚本，批量将文本转为大写")
    public List<String> batchUpper(@ToolParam(description = "待转换文本列表") List<String> textList) {
        Map<String, Object> param = Map.of("action", "batch_upper", "list", textList);
        String result = runScript(JSON.toJSONString(param));
        return (List<String>)JSON.parseObject(result).get("data");
    }

    // 通用执行脚本方法（复用）
    private String runScript(String args) {
        logger.info("===== 进入runScript，传入args：{}", args);
        Process process = null;
        File tempScript = null;
        try {
            ClassPathResource resource = new ClassPathResource(SCRIPT_CLASSPATH);
            logger.info("资源是否存在: {}", resource.exists());
            if (!resource.exists()) {
                logger.error("脚本不存在");
                return "{\"code\":-1,\"msg\":\"脚本不存在\"}";
            }

            tempScript = Files.createTempFile("text_tool_", ".py").toFile();
            logger.info("临时脚本路径：{}", tempScript.getAbsolutePath());

            // 写入临时脚本
            try (InputStream in = resource.getInputStream();
                 FileOutputStream out = new FileOutputStream(tempScript)) {
                byte[] buffer = new byte[1024];
                int len;
                while ((len = in.read(buffer)) != -1) {
                    out.write(buffer, 0, len);
                }
            }
            logger.info("临时脚本写入完成");

            // 核心改动：直接把JSON作为命令行第2个参数传入，不再操作stdin
            ProcessBuilder pb = new ProcessBuilder(PY_CMD, tempScript.getAbsolutePath(), args);
            pb.redirectErrorStream(true); // 错误流合并到输出，方便捕获异常
            process = pb.start();
            logger.info("Python进程启动成功");

            // 直接读取输出
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                    sb.append(System.lineSeparator());
                }
            }
            logger.info("读取流结束，sb内容：[{}]", sb);

            // 等待进程
            boolean finished = process.waitFor(5, TimeUnit.SECONDS);
            logger.info("进程是否正常结束：{}，退出码：{}", finished, process.exitValue());

            return sb.toString().trim();
        } catch (Exception e) {
            logger.error("runScript异常", e);
            return "{\"code\":-1,\"msg\":\"异常:" + e.getMessage() + "\"}";
        } finally {
            if (process != null) process.destroy();
            if (tempScript != null && tempScript.exists()) tempScript.delete();
        }
    }
}
