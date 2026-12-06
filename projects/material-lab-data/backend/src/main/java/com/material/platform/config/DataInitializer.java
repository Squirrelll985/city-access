package com.material.platform.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.material.platform.entity.*;
import com.material.platform.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(1)
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final SysRoleMapper roleMapper;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final ExpExperimentTypeMapper typeMapper;
    private final ExpDataFieldTemplateMapper templateMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        if (roleMapper.selectCount(null) == 0) {
            insertRole(1L, "实验人员", "EXPERIMENTER", "录入数据、项目、报告");
            insertRole(2L, "审核员", "AUDITOR", "审核与异常标记");
            insertRole(3L, "系统管理员", "ADMIN", "系统配置");
        }
        /* 演示账号：每次启动同步密码为 123456，避免因库里仍是旧密码导致无法登录 */
        String demoPwd = "123456";
        syncDemoUser("admin", demoPwd, "系统管理员", 3L);
        syncDemoUser("exp", demoPwd, "张实验", 1L);
        syncDemoUser("audit", demoPwd, "李审核", 2L);
        syncDemoUser("experimenter", demoPwd, "张实验", 1L);
        syncDemoUser("auditor", demoPwd, "李审核", 2L);
        if (permissionMapper.selectCount(null) == 0) {
            insertPerm(1L, "实验项目管理", "EXP_PROJECT", "api", "/projects");
            insertPerm(2L, "实验数据管理", "EXP_DATA", "api", "/data");
            insertPerm(3L, "数据分析", "EXP_ANALYSIS", "api", "/analysis");
            insertPerm(4L, "实验报告", "EXP_REPORT", "api", "/reports");
            insertPerm(5L, "审核项目", "AUDIT_PROJECT", "api", "/audit/projects");
            insertPerm(6L, "审核报告", "AUDIT_REPORT", "api", "/audit/reports");
            insertPerm(7L, "异常数据标记", "AUDIT_DATA_MARK", "api", "/audit/data");
            insertPerm(8L, "审核统计", "AUDIT_STATS", "api", "/statistics");
            insertPerm(9L, "用户管理", "ADMIN_USER", "api", "/admin/users");
            insertPerm(10L, "角色查询", "ADMIN_ROLE", "api", "/admin/roles");
            insertPerm(11L, "实验类型配置", "ADMIN_TYPE", "api", "/admin/experiment-types");
            insertPerm(12L, "数据备份", "ADMIN_BACKUP", "api", "/admin/backup");
            insertPerm(13L, "日志管理", "ADMIN_LOG", "api", "/admin/logs");
            for (long p = 1; p <= 4; p++) {
                insertRp(1L, p);
            }
            for (long p = 5; p <= 8; p++) {
                insertRp(2L, p);
            }
            for (long p = 1; p <= 13; p++) {
                insertRp(3L, p);
            }
        }
        if (typeMapper.selectCount(null) == 0) {
            ExpExperimentType t = new ExpExperimentType();
            t.setId(1L);
            t.setTypeName("金属材料拉伸试验");
            t.setTypeCode("METAL_TENSILE");
            t.setDescription("示例类型");
            t.setStatus(1);
            t.setReportTemplate("<h2>{{projectName}}</h2><p>类型：{{typeName}}</p><p>编号：{{projectNo}}</p>{{dataTable}}<p><b>结论：</b>（请根据数据填写）</p>");
            typeMapper.insert(t);
            insertTpl(1L, 1L, "试验温度", "temperature", "number", "℃", 0, 1);
            insertTpl(2L, 1L, "拉伸强度", "tensile_strength", "number", "MPa", 1, 2);
            insertTpl(3L, 1L, "延伸率", "elongation", "number", "%", 0, 3);
        }
    }

    private void insertRole(Long id, String name, String code, String remark) {
        SysRole r = new SysRole();
        r.setId(id);
        r.setRoleName(name);
        r.setRoleCode(code);
        r.setRemark(remark);
        roleMapper.insert(r);
    }

    /**
     * 按登录名同步用户：不存在则新增；存在则重置密码与状态，并保证绑定指定角色。
     */
    private void syncDemoUser(String username, String rawPwd, String realName, Long roleId) {
        String enc = passwordEncoder.encode(rawPwd);
        SysUser u = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (u == null) {
            SysUser nu = new SysUser();
            nu.setUsername(username);
            nu.setPassword(enc);
            nu.setRealName(realName);
            nu.setStatus(1);
            userMapper.insert(nu);
            SysUserRole ur = new SysUserRole();
            ur.setUserId(nu.getId());
            ur.setRoleId(roleId);
            userRoleMapper.insert(ur);
        } else {
            u.setPassword(enc);
            u.setRealName(realName);
            u.setStatus(1);
            userMapper.updateById(u);
            long bound = userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>()
                    .eq(SysUserRole::getUserId, u.getId())
                    .eq(SysUserRole::getRoleId, roleId));
            if (bound == 0) {
                SysUserRole ur = new SysUserRole();
                ur.setUserId(u.getId());
                ur.setRoleId(roleId);
                userRoleMapper.insert(ur);
            }
        }
    }

    private void insertPerm(Long id, String name, String code, String type, String path) {
        SysPermission p = new SysPermission();
        p.setId(id);
        p.setPermissionName(name);
        p.setPermissionCode(code);
        p.setType(type);
        p.setPath(path);
        permissionMapper.insert(p);
    }

    private void insertRp(Long roleId, Long permissionId) {
        SysRolePermission rp = new SysRolePermission();
        rp.setRoleId(roleId);
        rp.setPermissionId(permissionId);
        rolePermissionMapper.insert(rp);
    }

    private void insertTpl(Long id, Long typeId, String fn, String code, String ft, String unit, int req, int ord) {
        ExpDataFieldTemplate t = new ExpDataFieldTemplate();
        t.setId(id);
        t.setExperimentTypeId(typeId);
        t.setFieldName(fn);
        t.setFieldCode(code);
        t.setFieldType(ft);
        t.setUnit(unit);
        t.setIsRequired(req);
        t.setSortOrder(ord);
        templateMapper.insert(t);
    }
}
