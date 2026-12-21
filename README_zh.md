# ipdb-java
用于解析 IPIP.net 提供的IPDB格式离线数据库

# IPv4中国地级市精度试用版
[IPDB Database](https://www.ipip.net/product/client.html)

# 代码示例
## 定制版数据库
<pre>
        try {
            // City类可用于IPDB格式的IPv4/IPv6定制版本
            City db = new City("/path/to/ipiptest.ipdb");
            
            // db.find(address, language) 返回索引数组
            System.out.println(Arrays.toString(db.find("1.1.1.1", "CN")));

            // db.findInfo(address, language) 返回 CityInfo 对象
            CityInfo info = db.findInfo("118.28.1.1", "CN");
            System.out.println(info);

        } catch (Exception e) {
            e.printStackTrace();
        }
</pre>

## 风险数据库 V2

```java
Risk db = new Risk("/path/to/risk-v2.ipdb");
RiskV2Info info = db.findV2Info("1.1.1.1");
if (info != null) {
    System.out.println(info.getCountryCode());
    System.out.println(info.getFirstSeen());
    System.out.println(info.getLastSeen());
    System.out.println(info.getRiskType());
    System.out.println(info.getRiskScore());
}
```

`findV2Info` 使用 `CN` 语言字段，依次映射 `country_code`、`first_seen`、
`last_seen`、`risk_type` 和 `risk_score`。缺失的字符串字段返回空字符串，
评分缺失或为空时返回 `0`；评分不是有效的 Java `int`（包括溢出）时，查询抛出
`NumberFormatException`。未找到地址或不支持 `CN` 时返回 `null`。
调用方需处理构造函数的 `IOException`、查询的 `IPFormatException` 和
`InvalidDatabaseException`。原有 `findInfo()` / `RiskInfo` 接口保持不变。

### IPDB格式可支持的字段说明
<pre>
country_name : 国家名字 
region_name  : 省名字   
city_name    : 城市名字 
owner_domain : 所有者域名  
isp_domain  : 运营商域名   
latitude  :  纬度 
longitude : 经度    
timezone : 时区  
utc_offset : UTC时区    
china_admin_code : 中国行政区划代码
idd_code : 国家电话号码前缀
country_code : 国家2位代码 
continent_code : 大洲代码  
line : 线路，国内特色
idc : IDC |  VPN  
base_station : 基站 | WIFI
country_code3 : 国家3位代码 
european_union : 是否为欧盟成员国： 1 | 0 
currency_code : 当前国家货币代码   
currency_name : 当前国家货币名称   
anycast : ANYCAST      
usage_type: 应用类型/应用场景
district_name: 区县名称（仅中国,购买了区县级别） 
asn: ASNumber
route: route prefix
</pre>
