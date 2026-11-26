package com.supermarket.forecast.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.supermarket.forecast.entity.InventoryTxn;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface InventoryTxnMapper extends BaseMapper<InventoryTxn> {

    @Select("<script>"
            + "SELECT t.id, t.txn_no AS txnNo, t.store_id AS storeId, t.product_id AS productId, "
            + "t.txn_type AS txnType, t.qty, t.before_qty AS beforeQty, t.after_qty AS afterQty, "
            + "t.biz_no AS bizNo, t.operator, t.remark, t.txn_time AS txnTime, "
            + "p.product_name AS productName, p.product_code AS productCode, s.store_name AS storeName "
            + "FROM inventory_txn t JOIN product p ON t.product_id = p.id JOIN store s ON t.store_id = s.id "
            + "<where>"
            + "<if test='storeId != null'> AND t.store_id = #{storeId}</if>"
            + "<if test='txnType != null and txnType != \"\"'> AND t.txn_type = #{txnType}</if>"
            + "</where> ORDER BY t.txn_time DESC"
            + "</script>")
    Page<Map<String, Object>> selectTxnPage(Page<Map<String, Object>> page,
                                            @Param("storeId") Long storeId,
                                            @Param("txnType") String txnType);

    @Select("SELECT txn_type AS type, COUNT(*) AS cnt, SUM(qty) AS qty FROM inventory_txn "
            + "WHERE store_id = #{storeId} AND txn_time >= #{start} GROUP BY txn_type")
    List<Map<String, Object>> statTxnType(@Param("storeId") Long storeId, @Param("start") String start);
}
