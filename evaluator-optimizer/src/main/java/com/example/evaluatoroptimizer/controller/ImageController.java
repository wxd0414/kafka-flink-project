package com.example.evaluatoroptimizer.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ai.image.*;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.controller
 * @Project：SpringAiGraph
 * @name：ImageController
 * @Date：2026/6/14 13:09
 * @Filename：ImageController
 * @Description:
 * @Version: 1.0
 */

@RestController
public class ImageController {

    private final ImageModel imageModel;

    public ImageController(ImageModel imageModel){
        this.imageModel = imageModel;
    }
    private static final String DEFAULT_PROMPT = "情侣接吻的照片，特别有意境！";


    @RequestMapping("/single/image")
    public void singleImage(HttpServletResponse httpServletResponse){
        ImagePrompt imagePrompt = new ImagePrompt(DEFAULT_PROMPT);
        String imageUrl = imageModel.call(imagePrompt).getResult().getOutput().getUrl();
        try {
            URL url = URI.create(imageUrl).toURL();
            InputStream in = url.openStream();

            httpServletResponse.setHeader("Content-Type", MediaType.IMAGE_PNG_VALUE);
            httpServletResponse.getOutputStream().write(in.readAllBytes());
            httpServletResponse.getOutputStream().flush();
        } catch (IOException e) {
            httpServletResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @RequestMapping("/single/image/count")
    public ResponseEntity<Set<String>> singleImageCount(HttpServletResponse httpServletResponse){
        ImageOptions imageOption =
                ImageOptionsBuilder.builder()
                        .N(2)
                        .width(512)
                        .height(512)
                        .build();
        ImagePrompt imagePrompt = new ImagePrompt(DEFAULT_PROMPT,imageOption);
        ImageResponse response = imageModel.call(imagePrompt);
        Set<String> imageSet = response.getResults().stream().map(result -> result.getOutput().getUrl()).collect(Collectors.toSet());
        return ResponseEntity.ok(imageSet);
    }
}
