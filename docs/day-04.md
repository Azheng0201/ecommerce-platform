# Day 4 商品 CRUD 完整开发与参数校验

## 完整 CRUD
- 商品新增、修改、删除、分页查询及按ID查询
- 使用 DTO 接收前端参数

## 参数校验
- 引入 validation 依赖
- 使用@NotBlank、@NotNull、@Min 等注解进行参数校验
- 全局异常处理器对参数校验异常进行处理

## 今日完成
- [] 引入 spring-boot-starter-validation 依赖
- [] 使用 DTO 接收前端参数
- [] 编写完整 CRUD 接口
- [] GlobalExceptionHandler 拦截参数校验异常
- [] git commit

## 阻塞
- 问题：IDEA 报错'无法解析 Xxx'，但是字节码没问题
  解决：使用 VSCode 编写代码
- 问题：Spring MVC 报错 `Name for argument of type [java.lang.Integer] not specified`
  解决：在父 POM 的 `maven-compile-plugin` 中显示添加 `<parameters>true</parameters>` 配置

## 明日计划
- 收尾第一周