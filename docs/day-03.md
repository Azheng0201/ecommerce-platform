# Day 3 数据库设计与 MyBatis-Plus 接入

## 数据库设计
- Docker 启动 MySQL，并新建数据库 ecommerce
- Navicat 连接 ecommerce 数据库并创建 product 表

## MyBatis-Plus 接入
- product-service 模块 pom 引入 MyBaits-Plus 和 MySQL 依赖
- application.yml 配置 datasource 和 mybatis-plus

## 今日完成
- [] Docker 安装启动 MySQL 8
- [] product-service 模块引入 MyBaits-Plus 和 MySQL 驱动
- [] 配置 application.yml 数据源
- [] 编写实体类 Product 和 ProductMapper，跑通从数据库读取数据的接口
- [] git commit 完成

## 阻塞
- Docker 3306 端口冲突
解决：改用 3307
- provided 作用域导致 Lombok 不传递
解决：显示引入依赖

## 明日计划
- 数据库表设计
- MyBatis-Plus 接入