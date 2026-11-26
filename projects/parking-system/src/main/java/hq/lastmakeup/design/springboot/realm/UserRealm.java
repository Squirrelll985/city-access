package hq.lastmakeup.design.springboot.realm;

import hq.lastmakeup.design.springboot.entity.User;
import hq.lastmakeup.design.springboot.service.UserService;
import org.apache.shiro.authc.AuthenticationException;
import org.apache.shiro.authc.AuthenticationInfo;
import org.apache.shiro.authc.AuthenticationToken;
import org.apache.shiro.authc.LockedAccountException;
import org.apache.shiro.authc.SimpleAuthenticationInfo;
import org.apache.shiro.authc.UnknownAccountException;
import org.apache.shiro.authc.UsernamePasswordToken;
import org.apache.shiro.authz.AuthorizationInfo;
import org.apache.shiro.authz.SimpleAuthorizationInfo;
import org.apache.shiro.realm.AuthorizingRealm;
import org.apache.shiro.subject.PrincipalCollection;
import org.apache.shiro.util.ByteSource;

import java.util.Arrays;

/**
 * Shiro 自定义 Realm。
 * 认证：从 sys_user 读取用户，密码使用 MD5 + 用户自己的盐校验。
 * 授权：ADMIN 拥有全部权限，OPERATOR 只拥有业务查看/登记权限。
 */
public class UserRealm extends AuthorizingRealm {

    private UserService userService;

    public void setUserService(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected AuthenticationInfo doGetAuthenticationInfo(AuthenticationToken token) throws AuthenticationException {
        UsernamePasswordToken upToken = (UsernamePasswordToken) token;
        String username = upToken.getUsername();
        User user = userService.findByUsername(username);

        if (user == null) {
            throw new UnknownAccountException("用户名不存在");
        }
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new LockedAccountException("账号已被禁用");
        }

        // 第三个参数是盐，Shiro 会用 MD5 + 盐去比对数据库中的密文
        return new SimpleAuthenticationInfo(
                user,
                user.getPassword(),
                ByteSource.Util.bytes(user.getSalt()),
                getName()
        );
    }

    @Override
    protected AuthorizationInfo doGetAuthorizationInfo(PrincipalCollection principals) {
        User user = (User) principals.getPrimaryPrincipal();
        SimpleAuthorizationInfo info = new SimpleAuthorizationInfo();

        if ("ADMIN".equals(user.getRole())) {
            info.addRole("ADMIN");
            // ADMIN 拥有全部权限
            info.addStringPermission("*:*");
        } else {
            info.addRole("OPERATOR");
            // 操作员只负责日常业务，不能管理用户和查看系统日志
            info.addStringPermissions(Arrays.asList(
                    "lot:view",
                    "space:view", "space:edit",
                    "record:view", "record:add", "record:edit"
            ));
        }
        return info;
    }
}
