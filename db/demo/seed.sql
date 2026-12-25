-- 仅用于空的 fin_demo。全部商户和交易均为虚构，固定日期便于复核统计结果。
USE fin_demo;
SET NAMES utf8mb4;
START TRANSACTION;

-- 编号与前端 core.js 的分类列表一致。
INSERT INTO fin_demo.t_category (id,name,type,sort) VALUES
(1,'餐饮','EXPENSE',1),(2,'交通','EXPENSE',2),(3,'购物','EXPENSE',3),
(4,'居住','EXPENSE',4),(5,'娱乐','EXPENSE',5),(6,'医疗','EXPENSE',6),
(7,'教育','EXPENSE',7),(8,'人情','EXPENSE',8),(9,'其他','EXPENSE',9),
(10,'工资','INCOME',10),(11,'红包','INCOME',11),(12,'转账收款','INCOME',12),
(13,'其他收入','INCOME',13);

INSERT INTO fin_demo.t_category_rule (keyword,category_id) VALUES
('食堂',1),('面馆',1),('公交',2),('百货',3),('公寓',4),('影院',5),
('药房',6),('书屋',7),('礼品',8),('打印',9),('实习工资',10),('红包',11),
('转账收款',12),('稿费',13);

-- 先生成日期，再按不同周期生成交易。0 表示中性转账，不计入收入或支出。
INSERT INTO fin_demo.t_bill
(user_id,txn_time,txn_type,amount,category_id,merchant,product,payment_method,status,
 txn_no,from_account,to_account,category_source,remark)
WITH RECURSIVE dates(d) AS (
    SELECT DATE('2026-07-01')
    UNION ALL SELECT d + INTERVAL 1 DAY FROM dates WHERE d < '2026-12-25'
), items AS (
    SELECT d, 1 slot, 1 cat, '云杉食堂' shop, '午餐' item, 11.50 + MOD(DAYOFYEAR(d)*7,11) price FROM dates
    UNION ALL SELECT d,2,1,'月桥面馆','晚餐',16.80+MOD(DAYOFYEAR(d),9) FROM dates WHERE WEEKDAY(d) IN (1,3,5)
    UNION ALL SELECT d,3,2,'星港公交','通勤',2+MOD(DAY(d),3) FROM dates WHERE WEEKDAY(d)<5
    UNION ALL SELECT d,4,3,'松风百货','生活用品',39.90+MOD(DAYOFYEAR(d),51) FROM dates WHERE DAY(d) IN (6,19)
    UNION ALL SELECT d,5,4,'青叶公寓','房租',850 FROM dates WHERE DAY(d)=3
    UNION ALL SELECT d,6,5,'晚星影院','电影票',32.50 FROM dates WHERE DAY(d) IN (8,22)
    UNION ALL SELECT d,7,6,'白杏药房','日常用品',24.80 FROM dates WHERE DAY(d)=16 AND MOD(MONTH(d),2)=0
    UNION ALL SELECT d,8,7,'蓝帆书屋','专业书籍',48+MONTH(d) FROM dates WHERE DAY(d)=12
    UNION ALL SELECT d,9,8,'枫林礼品','生日礼物',88 FROM dates WHERE DAY(d)=18 AND MONTH(d) IN (8,11)
    UNION ALL SELECT d,10,9,'北门打印','资料打印',5.60 FROM dates WHERE DAY(d)=20
    UNION ALL SELECT d,11,10,'星湾工作室','实习工资',3000+50*MONTH(d) FROM dates WHERE DAY(d)=5
    UNION ALL SELECT d,12,11,'模拟好友甲','红包',66 FROM dates WHERE DAY(d)=9 AND MONTH(d) IN (9,12)
    UNION ALL SELECT d,13,12,'模拟好友乙','转账收款',45 FROM dates WHERE DAY(d)=13
    UNION ALL SELECT d,14,13,'纸舟编辑部','稿费',210 FROM dates WHERE DAY(d)=21 AND MOD(MONTH(d),2)=1
    UNION ALL SELECT d,15,0,'模拟银行','零钱充值',500 FROM dates WHERE DAY(d)=2
    UNION ALL SELECT d,16,3,'松风百货','冬季外套',329 FROM dates WHERE d='2026-11-11'
)
SELECT 1, TIMESTAMP(d,MAKETIME(CASE slot WHEN 1 THEN 12 WHEN 2 THEN 18 WHEN 3 THEN 8 ELSE 10+MOD(slot,10) END,MOD(slot*7+DAY(d),60),0)),
       CASE WHEN cat=0 THEN 'TRANSFER' WHEN cat>=10 THEN 'INCOME' ELSE 'EXPENSE' END,
       price,cat,shop,item,IF(cat=0,'模拟银行卡','零钱'),IF(cat>=10,'已收款','支付成功'),
       CONCAT('DEMO-',DATE_FORMAT(d,'%Y%m%d'),'-',slot),
       IF(cat=0,'模拟银行卡',NULL),IF(cat=0,'零钱',NULL),IF(cat=0,'NONE','RULE'),'虚构演示数据'
FROM items ORDER BY d,slot;
COMMIT;
