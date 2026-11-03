package com.graduation;

import org.mybatis.spring.annotation.MapperScan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

import java.nio.file.Paths;

@SpringBootApplication
@MapperScan("com.graduation.mapper")
public class GraduationApplication {

    private static final Logger log = LoggerFactory.getLogger(GraduationApplication.class);

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(GraduationApplication.class, args);
        printLogLocation(context.getEnvironment());
    }

    /** 启动时打印日志文件位置，避免上线后到处找日志。 */
    private static void printLogLocation(Environment env) {
        String logPath = Paths.get(env.getProperty("logging.file.path", "logs"))
                .toAbsolutePath().normalize().toString();
        String appName = env.getProperty("spring.application.name", "graduation-system");
        log.info("日志文件目录: {}", logPath);
        log.info("  应用日志: {}/app/{}.log（异常: {}/app/error.log）", logPath, appName, logPath);
        log.info("  统一认证日志: {}/cas/cas.log", logPath);
    }
}
