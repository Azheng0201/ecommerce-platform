# 分布式电商交易平台

基于 Spring Cloud Alibaba 的 B2C 交易系统个人项目，覆盖商品、购物车、订单、库存扣减和支付回调链路。

# 技术栈
- Java 17 / Spring Boot 3
- Nacos / Gateway / OpenFeign / Sentinel
- MyBatis-Plus / MySQL 8
- Redis / RabbitMQ
- Docker / docker-compose

## 模块
| 模块              | 说明   |
|-----------------|------|
| product-service | 商品服务 |
| order-service   | 订单服务 |
| stock-service   | 库存服务 |
| gateway-service | 网关   |
| common          | 公共依赖 |


## 本地启动
待补充。

## 关键设计
待补充：缓存一致性、消息可靠性、幂等、超时降级。

## 验证记录
待补充：压测、并发扣减、故障演练。