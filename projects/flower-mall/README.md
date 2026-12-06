# 花间集 · 鲜花商城系统

11 月归档的网站项目教学版。

## 系统截图

**商城首页**

![商城首页](docs/screenshots/home.jpg)

**鲜花商品列表**

![鲜花商品列表](docs/screenshots/products.jpg)

**购物车空状态**

![购物车空状态](docs/screenshots/cart.jpg)

## Python 环境与运行

~~~powershell
python -m pip install -r requirements.txt
$env:DEMO_ADMIN_PASSWORD = Read-Host '设置课堂管理员密码' -MaskInput
$env:DEMO_CUSTOMER_PASSWORD = Read-Host '设置课堂顾客密码' -MaskInput
python app.py
~~~

公开版保留应用源码和可公开的结构文件。导入教学数据时请使用合成记录或有权公开的数据。

## 本地配置

数据库连接只使用自行配置的本地环境变量。运行前根据源码中的配置变量和教学数据库结构设置凭据。

## 数据说明

由项目生成的缓存和分析结果放在本地。需要外部数据或模型时，按运行入口的输入说明准备你可以使用的数据，再生成结果。

## 教学账号

项目使用本地 SQLite，首次启动会建库。后台登录账号为 admin，顾客登录账号示例为 demo_customer_1，密码分别使用首次运行时设置的值。
