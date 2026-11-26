package com.lab.service;

import com.lab.common.PageResult;
import com.lab.dto.AuditDTO;
import com.lab.vo.RecordVO;

/**
 * 耗材出入库 / 领用记录服务
 */
public interface ConsumableRecordService {

    /** 我的领用记录分页 */
    PageResult<RecordVO> myPage(long page, long size, String status, String type);

    /** 管理员记录分页 */
    PageResult<RecordVO> adminPage(long page, long size, String status, String type, String keyword);

    /** 审批（通过时校验并扣减库存） */
    void audit(Long id, AuditDTO dto);
}
