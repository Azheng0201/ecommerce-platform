# 分布式电商交易平台

# 技术栈
- Java 17 / Spring Boot 3 
- Spring Cloud Alibaba
- MyBatis-Plus / MySQL
- Redis / RabbitMQ
- Elasticsearch
- Docker 

# 项目描述
- 微服务架构治理：基于 Spring Cloud Alibaba 搭建微服务架构，使用 Nacos 实现服务注册发现，Gateway 结合 JWT 实现统一网关路由与鉴权过滤，通过 request.mutate() 向下游透传用户信息。
- 缓存与高并发优化：针对高频商品查询，基于 Cache Aside 模式接入 Redis。使用 SETNX 实现互斥锁解决热点 Key 击穿问题，并通过空值缓存防止穿透。
- 异步解耦与分布式事务：订单核心链路引入 RabbitMQ 实现异步削峰，解耦库存扣减。消费端利用 Redis 业务唯一键实现幂等防重，结合数据库 stock >= quantity 乐观锁更新，彻底解决超卖问题。
- 高可用与流量防卫：整合 Sentinel 对核心接口配置 QPS 限流规则；结合 OpenFeign 的 Fallback 机制实现服务降级，避免单点故障引发雪崩效应。
- 全文检索：引入 Elasticsearch 解决 MySQL LIKE 模糊查询的性能瓶颈，实现商品毫秒级的全文检索，并设计实现了全量数据同步接口。


## 模块
| 模块              | 说明   |
|-----------------|------|
| product-service | 商品服务 |
| order-service   | 订单服务 |
| gateway-service | 网关   |
| common          | 公共依赖 |

## 项目架构
Gateway(8080) -> Nacos(服务发现) -> user-service(8082), order-service(8083), product-service(8081)


## 本地启动
git clone 项目到本地，`docker compose up -d` 一键启动依赖，MySQL 新建数据库 `ecommerce`，通过复制 `sql/schema.sql` 的建表语句到数据库中建表。启动 `product-service`、`order-service`、`user-service`和 `gateway-service`

## 核心
- 基于 JWT 和 Gateway 的统一鉴权
- Redis 缓存及分布式锁防击穿
- RabbitMQ 异步解耦及消费幂等
- Sentinel 限流降级
- Elasticsearch 全文搜索

## 验证记录
商品详情接口压测：50 并发线程数5秒逐渐启动（100个线程1s打完对普通笔记本来说压力太大）
工具 -- JMeter
|| 首次请求无缓存 | 首次请求有缓存 | 
|-------|--|--|
| 吞吐量 | 144.2/sec | 876.8/sec |
| 平均耗时    | 65ms          | 32ms          |

验证结果：引入 Redis 缓存能够提升性能。
