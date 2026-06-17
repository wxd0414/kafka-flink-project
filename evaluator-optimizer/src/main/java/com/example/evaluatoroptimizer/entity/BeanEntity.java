package com.example.evaluatoroptimizer.entity;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.entiry
 * @Project：SpringAiGraph
 * @name：BeanEntity
 * @Date：2026/6/13 18:29
 * @Filename：BeanEntity
 * @Description:
 * @Version: 1.0
 */


@JsonPropertyOrder({"title", "date", "author", "content"}) // 指定属性的顺序
public class BeanEntity {

    private String title;
    private String author;
    private String date;
    private String content;

    @Override
    public String toString() {
        return "BeanEntity{" +
                "title='" + title + '\'' +
                ", author='" + author + '\'' +
                ", date='" + date + '\'' +
                ", content='" + content + '\'' +
                '}';
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
