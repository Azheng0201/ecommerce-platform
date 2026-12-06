# 决策日志

## 2026-11-19 Step 1: 为什么先单体后拆分
- 背景：个人项目时间有限，先保证交易主链路跑通。
- 决策：前 5 周用单体模块化开发，后 6 周再拆微服务。
- 取舍：前期不引入注册中心和网关，降低调试成本；后期拆分时保留清晰模块边界。
- 失败/风险：如果模块边界划不清，后期拆分成本高。应对：按商品、订单、库存划分包和接口。

## 2026-11-20 Step 2: 为什么使用 Maven 多模块与统一返回体
- 背景：项目初期为单体，但后期要拆分微服务。
- 决策：使用 Maven 多模块（parent + common + product），将通用逻辑（统一返回、异常处理）抽到 common。
- 取舍：多模块配置略繁琐，但避免了后期微服务拆分时重复造轮子。统一返回体便于前端/网关统一处理。

## 2026-11-21 Step 3: 为什么选择 MyBatis-Plus 而不是 JPA
- 背景：商品、订单等核心业务需要频繁的 CRUD 和动态 SQL。
- 决策：引入 MyBatis-Plus 3.5.x
- 取舍：JPA 自动化程度更高，但在复杂查询时不如 MyBatis 灵活。MyBatis-Plus 保留了手写复杂 SQL 的能力，同时提供了通用的 BaseMapper 减少样板代码，更契合当前场景。
- 风险/避坑：分页查询必须手动配置 `MybatisPlusInterceptor` 和 `PaginationInnerInterceptor` 插件，否则 `Page` 对象不会生效，而是全表查询。

## 2026-11-22 Step 4: 参数校验
- 决策：使用 `spring-boot-starter-validation` 结合 DTO 进行参数校验，避免将实体类直接暴露给前端。
- 机制：在 DTO 字段上使用 `@NotBlank`、`@Min` 等注解，Controller 参数加 `@Valid` 触发校验；在 `GlobalExceptionHandler` 中拦截 `MethodArgumentNotValidException` 并返回统一错误提示。

## 2026-11-23 Step 5: 第一周收尾
- 背景：接下来开发用户和购物车。
- 决策：完善 sql/schema.sql 文件。

## 2026-11-24 Step 6: 用户模块与 JWT 鉴权

### 安全与鉴权设计
- **密码加密**：引入 `spring-security-crypto`，使用 `BCryptPasswordEncoder` 对用户密码进行加盐哈希。
- **无状态登录**：使用 JWT (JSON Web Token)替代传统的 Session。服务端不需要存储会话状态，非常适合后续的微服务水平扩展。
- **拦截器鉴权**：编写 `JwtInterceptor` 拦截请求，校验 Header 中的 `Authorization` Token。若 Token 非法或过期，抛出 401 业务异常，由全局异常处理器统一返回。


## 2026-11-25 Step 7: 购物车与跨服务调用

### 1. 跨服务通信选型
- **决策**：使用 `RestTemplate` 进行服务间的同步 HTTP 调用。
- **取舍**：虽然 Spring Cloud 体系推荐使用 Feign，但在项目单体拆分的早期，使用 `RestTemplate` 能最直观地理解 HTTP 调用的本质，后续接入 Nacos 后再无缝替换为 OpenFeign。

### 2. 排坑与踩雷
- **JWT Payload 类型转换异常**：拦截器从 JWT 中解析出的 `userId` 底层是 `Integer`, Controller 直接强转 `(Long)` 抛出了 `ClassCastException`。解决：使用 `((Number) obj).longValue()` 进行安全转换。
- **唯一索引防重**：购物车依赖 DB 层的 `uk_user_product` 唯一索引，配合代码层的 `selectOne` 判断，实现同一商品数量累加，避免脏数据。

## 2026-11-26 Step 8: 订单主链路与本地事务

### 1. 订单号生成策略
- **决策**：使用“时间戳（yyyyMMddHHmmss） + 6位随机数”生成订单号。
- **理由**：UUID 字符串太长且无序，会导致 MySQL B+ 树索引页分裂，影响插入性能。时间戳+随机数既能保证全局唯一，又具备一定的递增趋势特征。

### 2. 价格校验防篡改
- **风险**：前端传入的购物车价格不可信，容易被抓包篡改。
- **决策**：下单时通过 `RestTemplate` 调用商品服务，获取当前最新价格

### 3. 本地事务与分布式事务的边界
- **现状**：在 `OrderService.createOrder` 使用了 `@Transactional` 保证本地库（订单、购物车）的一致性。
- **痛点**：如果本地事务回滚，但远程调用已经扣减了库存，会造成“少卖”问题。
- **后续演进**：后续引入消息队列（RabbitMQ）实现最终一致性，或使用 Seata AT 模式解决。

## 2026-11-27 Step 9: 支付回调与接口幂等性设计

### 1. 订单状态机
- **状态定义**：0-待支付，1-已支付，2-已取消。
- **流转规则**：只允许 0 -> 1 或 0 -> 2。已支付和已取消的订单不能被再次修改。

### 2. 幂等性设计 （乐观锁）
- **痛点**：第三方支付网关会重复发送回调通知，如果只做 `if(status == 0)` 的代码判断，并发状态下可能会出现脏写。
- **解决**：利用数据库的行锁，使用 CAS (Compare And Swap) 思想。执行 `UPDATE orders SET status = 1 WHERE order_no = ? AND status = 0`。
- **优势**：依靠数据库的单机事务和行锁，保证了并发下只有一个请求能更新成功，影响行数大于 0 的请求才继续执行后续任务，完美实现了接口的幂等性。


## 2026-11-28 Step 10: Redis 缓存与高并发防护

### 1. 缓存模式选型
- **决策**：使用 Cache Aside(旁路缓存)模式。读请求先查缓存，未命中查 DB 并回写；写请求直接更新 DB，然后删除缓存。
- **取舍**：实现简单，适用读多写少场景。

### 2. 解决缓存穿透（查不存在的数据）
- **机制**：如果 DB 也没有该数据，向 Redis 写入一个空字符串 `""`，并设置一个较短的 TTL。
- **优点**：拦截大量非法的 ID 攻击，保护数据库。

### 3. 解决缓存击穿（热点 key 失效瞬间）
- **机制**：使用 Redis 的 `setIfAbsent` (即 SETNX)实现互斥锁。只允许一个线程去查 DB 重建缓存，其他线程休眠重试。

### 4. 解决缓存雪崩（大量 key 同时失效）
- **机制**：在设置过期时间时，增加随机抖动，避免在同一时刻大批量失效。


## 2026-11-28 Step 11: 并发库存扣减与防超卖设计

### 1. 超卖问题
- 高并发下，传统的“先查询库存、再判断、后更新”逻辑存在时间差，会导致多个线程判断库存充足，然后分别扣减，造成库存为负数（超卖）。

### 2. 解决方案：数据库乐观锁（CAS）
- 将判断和扣减合并为一条 SQL: `UPDATE product SET stock = stock - #{quantity} WHERE id = #{id} AND stock >= #{quantity}`。
- 依靠 MySQL 的 InnoDB 行级锁，保证更新的原子性。

### 3. 缓存一致性处理
- 库存扣减成功后，必须同步删除 Redis 中的商品缓存，保证下次查询能回源到数据库获取最新库存。


## 2026-11-29 Step 12: 微服务架构演进（Nacos + OpenFeign）

### 1. 为什么引入 Nacos 和 OpenFeign？
- **痛点**：之前使用 `RestTemplate` 硬编码 `http://localhost:8081` 进行跨服务调用，无法适应多实例部署、负载均衡和 IP 变更。
- **Nacos**：作为注册中心，服务启动时自动注册自己的 IP 和端口，调用方通过服务名去 Nacos 拉取可用实例列表，实现了服务发现。
- **OpenFeign**：声明式 HTTP 客户端。只需编写接口并加注解，底层自动实现 HTTP 请求的发送。

### 2. 版本对齐
- Spring Boot 3.2.5 对应 Spring Cloud 2023.0.1, 以及 Spring Cloud Alibaba 2023.0.1.0.

### 3. 负载均衡
- 引入 `spring-cloud-starter-loadbalancer`, Feign 发起调用时会自动轮询 Nacos 中该服务的多个健康实例，实现客户端负载均衡。


## 2026-11-30 Step 13: API 网关 Gateway 与统一鉴权

### 1. 为什么要引入网关？
- 隐藏内部微服务的端口，外部请求统一从 8080 网关进入。
- 统一鉴权：将 JWT 校验从各个微服务统一上移到网关，微服务只专注业务（单一职责原则）。

### 2. 网关鉴权与数据传递
- 使用 Gateway 的 `GlobalFilter` 拦截请求。
- 解析 JWT 成功后，把用户信息（userId）放到 Request Header，通过 `request.mutate()` 转发给下游微服务。
- 下游微服务直接通过 `@RequestHeader` 获取用户 ID。

### 3. WebFlux 编程模型
- Spring Cloud Gateway 基于 Netty 和 WebFlux，是响应式非阻塞的，不能使用传统的 `HttpServletRequest` 和 `HandlerInterceptor`, 必须使用 `ServerWebExchange` 和 `Mono<Void>`。


## 2026-12-01 Step 14: Sentinel 流量防卫与降级

### 1. 限流与熔断降级机制
- **限流**：通过 `@SentinelResource` 结合 QPS 阈值配置，成功验证了超载流量触发 `blockHandler` 快速失败，保护了核心接口。
- **熔断降级**：通过 Feign 整合 Sentinel，当商品服务下线时，秒级触发 `ProductFeignFallback` 兜底逻辑，避免了订单服务线程被耗尽引发雪崩。

### 2. 踩坑记录：Spring Boot 3 中 Sentinel 降级配置失效
- **现象**：商品服务宕机后，请求依然抛出 500 原生 Feign 异常，没有进入 fallback 降级类。
- **原因**：在 Spring Cloud 2023 的版本迭代中，开启 Feign 整合 Sentinel 的配置前缀发生了变更。仅配置新版或旧版前缀有时都不生效。
- **终极解决**：在 `application.yml` 中**同时保留新旧两套配置**，实现了“双重保险”，降级瞬间生效。


## 2026-12-02 Step 15: RabbitMQ 异步解耦与幂等设计

### 1. 业务痛点与解耦方案
- **痛点**：原先下单同步调用扣库存，导致响应慢，且商品服务故障会直接导致下单失败。
- **决策**：引入 RabbitMQ。订单服务创建订单后，只需向 MQ 投递一条扣库存消息，立即返回成功。
- **收益**：接口响应时间从几十毫秒降低到 5ms 以内；起到了“削峰填谷”的作用。

### 2. 消费幂等性设计
- **机制**：RabbitMQ 在网络异常时会有重试机制。为了防止重复扣减，消费者利用 Redis 的 `setIfAbsent` (SETNX) 设置了业务唯一键 `orderNo + productId`。
- **效果**：处理前先抢占锁，抢占成功才执行业务，执行失败则删除锁允许重试，完美保证了消费的幂等性。

### 3. 排坑记录：Spring AMQP 3.1.x 安全拦截
- **现象**：消息发送后，消费端报 `SecurityException: Attempt to deserialize unauthorized class java.util.HashMap`。
- **原因**：Spring AMQP 高版本为防止反序列化漏洞，默认禁用了 Java 原生序列化的类白名单。发消息时默认使用的 `SimpleMessageConverter` 会附带类名元数据，触发安全校验。
- **解决**：在生产者和消费者两端统一配置 `Jackson2JsonMessageConverter`，使用 JSON 格式传输数据，避免类名校验。


## 2026-12-03 Step 16: Elasticsearch 全文检索

### 1. 为什么引入 Elasticsearch？
- **痛点**：MySQL 的 `LIKE '%xxx%'` 查询无法走索引，全表扫描性能极差，且无法进行相关度排序。
- **优势**：ES 基于倒排索引（Inverted Index），能实现毫秒级的全文检索，并且支持分词、高亮和复杂的聚合分析。

### 2. 架构设计：MySQL 与 ES 的数据同步
- **策略**：采用“MySQL 作为主库，ES 作为查询库”。当前阶段使用了全量同步接口将数据从 MySQL 刷入 ES。

### 3. 分词器（Analyzer）
- **默认分词**：当前使用的是 ES 自带的 `standard` 分词器，对英文是按空格切分，对中文是单字切分。


## 2026-12-04 Step 17: 环境编排与性能压测

### 1. Docker Compose 编排
- 将项目依赖的 6 大中间件（MySQL，Redis，Nacos，Sentinel，RabbitMQ，ES）统一整理到 `docker-compose.yml` 中，实现了“一键启动开发环境”，极大提升了开发效率。

### 2. 性能压测数据
- **测试工具**：Apache JMeter。
- **测试场景**：50 并发压测商品详情接口。
- **测试结果**：在引入 Redis 缓存（Cache Aside 模式）后，商品详情接口的 TPS 达到 `872.2/sec`。相较于直接查 MySQL，性能提升了 `5` 倍。（个人笔记本电脑性能有限）。

## 2026-12-05 Step 18: order-service 微服务拆分
- **现状**：user-service里面包含订单服务核心代码。
- **决策**：将 order-service 拆分出来并完善项目（更新网关路由）


## 2026-12-06 Step 19: 基于 AOP 的自定义 RBAC 权限控制

### 1. 设计思路
- **认证与授权分离**：网关层负责解析 JWT 进行认证，并将解析出的角色信息放入 Header（`X-User-Roles`）透传给下游微服务。微服务层不再关心 Token，直接信任网关传来的角色头。
- **轻量级 RBAC**：没有引入沉重的 Spring Security，而是基于 Spring AOP + 自定义注解 `@RequireRole`，实现了细粒度的接口级权限控制。

### 2. 核心实现
- 使用 `@Aspect` 切面拦截标注了 `@RequireRole` 的方法。
- 通过 `RequestContextHolder` 获取当前请求的 Header，提取角色字符串并比对。若无权限，直接抛出 `BusinessException(403)`。