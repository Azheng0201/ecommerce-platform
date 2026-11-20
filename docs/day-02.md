# Day 2 搭建 Maven 多模块工程 

## Maven 多模块
- ecommerce-platform 模块：父模块。
- common 模块
- product-service 模块：启动类，配置文件 application.yml，控制器 controller 提供接口

## 今日完成
- [] 根目录配置 pom.xml，作为父工程管理版本
- [] common 模块建好，包含统一返回体、全局异常处理器、自定义业务异常
- [] product-service 模块建好，能启动，提供一个测试接口返回统一格式
- [] git commit 完成
- [] decision-log / day-02

## 阻塞
- "无法解析方法 warn"但Maven构建成功。
原因：IDE 未开启注解处理
解决：开启 IDEA 注解处理器并清理缓存

## 明日计划
- 数据库表设计
- MyBatis-Plus 接入