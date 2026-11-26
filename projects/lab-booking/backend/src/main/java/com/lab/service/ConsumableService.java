package com.lab.service;

import com.lab.common.PageResult;
import com.lab.dto.ApplyDTO;
import com.lab.dto.ConsumableDTO;
import com.lab.dto.StockDTO;
import com.lab.entity.Consumable;
import com.lab.vo.RecordVO;

/**
 * 耗材服务
 */
public interface ConsumableService {

    /** 分页查询（关键字匹配名称/规格） */
    PageResult<Consumable> page(long page, long size, String keyword);

    /** 新增耗材 */
    Consumable create(ConsumableDTO dto);

    /** 修改耗材 */
    Consumable update(Long id, ConsumableDTO dto);

    /** 删除耗材（存在记录时报错） */
    void delete(Long id);

    /** 管理员出入库：直接改库存并写 APPROVED 记录 */
    RecordVO stock(Long id, StockDTO dto);

    /** 学生领用申请：写 PENDING 记录 */
    RecordVO apply(ApplyDTO dto);
}
