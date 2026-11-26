package com.bs.entity;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * 操作日志实体类，对应数据表 t_operate_log。
 * 管理员禁用/启用用户、重置用户密码时写入。
 */
public class OperateLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 日志编号 */
    private Integer id;
    /** 操作人编号 */
    private Integer operatorId;
    /** 操作人姓名（关联查询获得） */
    private String operatorName;
    /** 被操作用户编号 */
    private Integer targetUserId;
    /** 被操作用户登录名（关联查询获得） */
    private String targetUsername;
    /** 操作类型：禁用用户、启用用户、重置密码、新增用户、修改用户 */
    private String operateType;
    /** 操作时间 */
    private Timestamp operateTime;
    /** 备注说明 */
    private String remark;

    public OperateLog() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Integer operatorId) {
        this.operatorId = operatorId;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public void setOperatorName(String operatorName) {
        this.operatorName = operatorName;
    }

    public Integer getTargetUserId() {
        return targetUserId;
    }

    public void setTargetUserId(Integer targetUserId) {
        this.targetUserId = targetUserId;
    }

    public String getTargetUsername() {
        return targetUsername;
    }

    public void setTargetUsername(String targetUsername) {
        this.targetUsername = targetUsername;
    }

    public String getOperateType() {
        return operateType;
    }

    public void setOperateType(String operateType) {
        this.operateType = operateType;
    }

    public Timestamp getOperateTime() {
        return operateTime;
    }

    public void setOperateTime(Timestamp operateTime) {
        this.operateTime = operateTime;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
