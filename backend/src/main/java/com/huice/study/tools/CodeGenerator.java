package com.huice.study.tools;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.generator.FastAutoGenerator;
import com.baomidou.mybatisplus.generator.config.TemplateType;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/**
 * MyBatis Plus 代码生成器，根据数据库表自动生成 Entity / Mapper 代码。
 */
public class CodeGenerator {

    // ======== 数据库连接配置 ========
    // JDBC（Java Database Connectivity）：Java 连接数据库的标准接口
    // URL 参数说明：
    //   useUnicode=true&characterEncoding=utf-8：使用 UTF-8 编码
    //   useSSL=false：不使用 SSL 加密（内网环境）
    //   serverTimezone=Asia/Shanghai：设置时区为北京时间
    //   allowPublicKeyRetrieval=true：允许获取公钥（MySQL 8+ 需要）
    private static final String DB_URL = "jdbc:mysql://8.130.11.169:3310/study?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "4Rpt7l!6DpA";

    public static void main(String[] args) {
        // System.getProperty("user.dir")：获取当前工作目录（项目根路径）
        String projectPath = System.getProperty("user.dir");

        String infraPackage = "com.huice.study.infrastructure";
        String entityPackage = infraPackage + ".mapper.entity";
        String mapperPackage = infraPackage + ".mapper";

        // ======== FastAutoGenerator：MyBatis Plus 3.5+ 代码生成器 ========
        // 链式调用（Builder 模式）：每个 .method() 返回自身，可以继续调用
        // 参考：https://baomidou.com/guides/code-generator/
        FastAutoGenerator.create(DB_URL, DB_USER, DB_PASSWORD)
                // 全局配置
                .globalConfig(builder -> builder
                        .author("generator")
                        .outputDir(projectPath + "/src/main/java")
                        .disableOpenDir())
                // 包名配置：生成的 Java 文件所在包路径
                .packageConfig(builder -> builder
                        .parent(infraPackage)
                        .entity("mapper.entity")
                        .mapper("mapper.mapper"))
                // 策略配置
                .strategyConfig(builder -> builder
                        .entityBuilder()
                        .enableLombok()            // 生成的 Entity 使用 @Data 注解
                        .idType(IdType.ASSIGN_ID)  // 主键策略：分布式雪花 ID
                        .formatFileName("%sEntity"))// 文件名后缀：Warehouse → WarehouseEntity
                // 不生成 Controller / Service / XML（本项目通过 Mapper XML 手写 SQL）
                .templateConfig(builder -> builder
                        .disable(TemplateType.CONTROLLER, TemplateType.SERVICE, TemplateType.SERVICE_IMPL, TemplateType.XML))
                .execute();

        // ======== 生成后处理 ========
        // 获取 Entity 和 Mapper 的生成目录
        String entityDir = projectPath + "/src/main/java/" + entityPackage.replace('.', '/');
        String mapperDir = projectPath + "/src/main/java/" + mapperPackage.replace('.', '/');

        // 重命名文件以适配项目命名规范
        renameEntityFiles(entityDir);
        renameMapperFiles(mapperDir);
        System.out.println("=== Generation Complete ===");
    }

    // ======== 为 Entity 文件添加 Entity 后缀 ========
    // 生成器生成的是 Warehouse.java，项目规范要求 WarehouseEntity.java
    // 所以需要重命名文件，同时修正类名
    private static void renameEntityFiles(String entityDir) {
        File dir = new File(entityDir);
        if (!dir.exists()) return;

        // 筛选出 .java 文件且文件名不含"Entity"（防止重复重命名）
        File[] files = dir.listFiles((d, name) -> name.endsWith(".java") && !name.contains("Entity"));
        if (files == null) return;

        for (File file : files) {
            String oldName = file.getName();
            String newName = oldName.replace(".java", "") + "Entity.java";
            File newFile = new File(dir, newName);
            if (!newFile.exists()) {
                if (file.renameTo(newFile)) {
                    // 重命名后需要修正文件内的 class 声明
                    fixEntityClassName(newFile);
                    System.out.println("Renamed: " + oldName + " -> " + newName);
                }
            } else {
                System.out.println("Skipped (exists): " + oldName);
            }
        }
    }

    // ======== 修正 Entity 类的 class 声明 ========
    // 文件名改为 WarehouseEntity.java 后，类名也要改为 WarehouseEntity
    // 用正则替换 "public class Warehouse " → "public class WarehouseEntity "
    private static void fixEntityClassName(File file) {
        try {
            String content = new String(Files.readAllBytes(file.toPath()));
            content = content.replaceFirst("public class \\w+ ", "public class " + file.getName().replace(".java", "") + " ");
            Files.write(file.toPath(), content.getBytes());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ======== 为 Mapper 接口添加 I 前缀 ========
    // 生成器生成的是 WarehouseMapper.java，项目规范要求 IWarehouseMapper.java
    // 同样需要重命名文件和修正接口声明
    private static void renameMapperFiles(String mapperDir) {
        File dir = new File(mapperDir);
        if (!dir.exists()) return;

        File[] files = dir.listFiles((d, name) -> name.endsWith("Mapper.java"));
        if (files == null) return;

        for (File file : files) {
            String className = file.getName().replace("Mapper.java", "");
            String newName = "I" + className + "Mapper.java";
            File newFile = new File(dir, newName);
            if (!newFile.exists()) {
                if (file.renameTo(newFile)) {
                    fixMapperClassName(newFile, "I" + className + "Mapper");
                    System.out.println("Renamed: " + file.getName() + " -> " + newName);
                }
            } else {
                System.out.println("Skipped (exists): " + file.getName());
            }
        }
    }

    // ======== 修正 Mapper 接口的 interface 声明 ========
    private static void fixMapperClassName(File file, String newClassName) {
        try {
            String content = new String(Files.readAllBytes(file.toPath()));
            content = content.replaceFirst("public interface \\w+ ", "public interface " + newClassName + " ");
            Files.write(file.toPath(), content.getBytes());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}