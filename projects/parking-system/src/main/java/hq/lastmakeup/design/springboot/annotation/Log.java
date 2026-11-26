package hq.lastmakeup.design.springboot.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 自定义日志注解。
 * 标注在 Controller 方法上，AOP 会把该次请求记录为 OPERATION 类型日志；
 * 未标注的 Controller 请求记录为 VISIT 类型日志。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Log {

    /** 业务模块，例如：停车场、车位、停车记录。 */
    String module() default "";

    /** 操作描述，例如：新增停车场。 */
    String operation() default "";
}
