package com.campus.canteen.mapper;

import com.campus.canteen.domain.CanteenOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OrderMapper {

    int insertOrder(CanteenOrder order);

    CanteenOrder findById(@Param("id") Long id);

    CanteenOrder findByOrderNo(@Param("orderNo") String orderNo);

    List<CanteenOrder> listByUser(@Param("userId") Long userId);

    int updatePaid(@Param("id") Long id, @Param("pickupCode") String pickupCode);

    int markCompleted(@Param("id") Long id);

    int countActivePickupCode(@Param("code") String code);

    CanteenOrder findPaidByPickupCode(@Param("code") String code);
}
