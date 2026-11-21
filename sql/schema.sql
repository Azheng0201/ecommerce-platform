CREATE TABLE `product` (
   `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
   `name` varchar(128) NOT NULL COMMENT '商品名称',
   `price` decimal(10, 2) NOT NULL COMMENT '商品价格',
   `stock` int NOT NULL DEFAULT '0' COMMENT '库存',
   `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1上架，0下架',
   `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
   `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
   PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

INSERT INTO `product` (`name`, `price`, `stock`, `status`) VALUES ('Java编程思想', 99.00, 100,1);