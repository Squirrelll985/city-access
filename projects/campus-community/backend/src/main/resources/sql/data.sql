USE campus_community;

-- 密码均为 123456
SET @pwd = '$2a$10$hJ1tGNejirXNJrtsm6chU.uSaNHS8nOYhCyuwZ0QqNw7USjpy1Fju';

INSERT INTO sys_role (id, role_name, role_code, description) VALUES
(1, '系统管理员', 'ADMIN', '拥有全部管理权限'),
(2, '教师', 'TEACHER', '教师用户'),
(3, '学生', 'STUDENT', '学生用户');

INSERT INTO sys_user (id, username, password, nickname, avatar, email, phone, role_type, status) VALUES
(1, 'admin', @pwd, '系统管理员', 'https://api.dicebear.com/7.x/avataaars/svg?seed=admin', 'admin@campus.edu.cn', '00000000001', 'ADMIN', 1),
(2, 'teacher', @pwd, '张老师', 'https://api.dicebear.com/7.x/avataaars/svg?seed=teacher', 'teacher@campus.edu.cn', '00000000002', 'TEACHER', 1),
(3, 'student', @pwd, '李同学', 'https://api.dicebear.com/7.x/avataaars/svg?seed=student', 'student@campus.edu.cn', '00000000003', 'STUDENT', 1),
(4, 'student2', @pwd, '王同学', 'https://api.dicebear.com/7.x/avataaars/svg?seed=student2', 'student2@campus.edu.cn', '00000000004', 'STUDENT', 1);

INSERT INTO sys_user_role (user_id, role_id) VALUES (1,1), (2,2), (3,3), (4,3);

INSERT INTO sys_menu (id, parent_id, menu_name, menu_code, path, component, icon, sort, type, permission) VALUES
(1, 0, '工作台', 'dashboard', '/dashboard', 'dashboard/Dashboard', 'DataAnalysis', 1, 1, 'dashboard:view'),
(2, 0, '公告中心', 'notices', '/notices', 'notice/NoticeList', 'Bell', 2, 1, 'notice:view'),
(3, 0, '校园论坛', 'forum', '/forum', 'forum/PostList', 'ChatDotRound', 3, 1, 'post:view'),
(4, 0, '建议反馈', 'suggestions', '/suggestions', 'suggestion/SuggestionList', 'EditPen', 4, 1, 'suggestion:view'),
(5, 0, '私信消息', 'messages', '/messages', 'message/MessageCenter', 'Message', 5, 1, 'message:view'),
(6, 0, '个人中心', 'profile', '/profile', 'profile/Profile', 'User', 6, 1, 'profile:view'),
(10, 0, '系统管理', 'admin', '/admin', null, 'Setting', 10, 0, null),
(11, 10, '用户管理', 'users', '/admin/users', 'admin/UserManage', 'UserFilled', 1, 1, 'user:manage'),
(12, 10, '角色权限', 'roles', '/admin/roles', 'admin/RoleManage', 'Lock', 2, 1, 'role:manage'),
(13, 10, '公告管理', 'notice-manage', '/admin/notices', 'admin/NoticeManage', 'Notification', 3, 1, 'notice:manage'),
(14, 10, '建议审核', 'suggestion-audit', '/admin/suggestions', 'admin/SuggestionAudit', 'DocumentChecked', 4, 1, 'suggestion:audit'),
(15, 10, '系统设置', 'settings', '/admin/settings', 'admin/SystemSettings', 'Tools', 5, 1, 'setting:manage');

INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(1,1),(1,2),(1,3),(1,4),(1,5),(1,6),(1,10),(1,11),(1,12),(1,13),(1,14),(1,15),
(2,1),(2,2),(2,3),(2,4),(2,5),(2,6),
(3,1),(3,2),(3,3),(3,4),(3,5),(3,6);

INSERT INTO forum_category (id, category_name, description, sort, status) VALUES
(1, '学习交流', '课程讨论、学习方法分享', 1, 1),
(2, '校园生活', '日常生活、活动分享', 2, 1),
(3, '就业实习', '求职经验、实习机会', 3, 1),
(4, '技术分享', '编程、技术探讨', 4, 1);

INSERT INTO forum_post (user_id, category_id, title, content, tags, view_count, like_count, comment_count, favorite_count, is_top, status) VALUES
(2, 1, '高等数学期末复习经验分享', '整理了一份高数复习笔记，涵盖极限、微积分、级数等重点章节，希望对大家有帮助。建议结合教材例题和历年真题进行练习。', '高数,复习,学习', 256, 42, 3, 18, 1, 1),
(3, 2, '校园樱花季摄影大赛开始啦！', '学校摄影社将于下周举办樱花季摄影大赛，欢迎同学们踊跃参与。作品提交截止日期为4月15日，优秀作品将在图书馆展出。', '摄影,活动,樱花', 189, 35, 2, 12, 0, 1),
(4, 4, 'Vue3 + Spring Boot 全栈开发心得', '分享我在开发校园社区系统过程中的一些经验，包括前后端分离架构、JWT认证、MyBatis Plus使用技巧等。', 'Vue3,SpringBoot,全栈', 312, 58, 4, 25, 1, 1),
(2, 3, '2024届毕业生求职指南', '整理了互联网、金融、教育等行业的求职时间线和面试技巧，附带简历模板下载链接。', '求职,就业,简历', 178, 29, 1, 15, 0, 1),
(3, 1, '英语四级备考30天计划', '距离四级考试还有30天，制定了一份详细的备考计划，包括词汇、听力、阅读、写作各模块的时间分配。', '英语,四级,备考', 145, 22, 2, 8, 0, 1);

INSERT INTO forum_comment (post_id, user_id, parent_id, content, like_count) VALUES
(1, 3, 0, '感谢分享！正好在复习高数，笔记太及时了', 5),
(1, 4, 0, '请问有没有配套的习题答案？', 2),
(1, 2, 2, '习题答案我发在评论区了，需要的同学自取', 3),
(3, 2, 0, '写得很详细，对我帮助很大', 8),
(3, 3, 0, 'JWT那块能再详细讲讲吗？', 4),
(3, 4, 5, '我写了一篇JWT详解，链接在签名里', 2);

INSERT INTO post_like (post_id, user_id) VALUES (1,3),(1,4),(3,2),(3,3),(4,3);
INSERT INTO post_favorite (post_id, user_id) VALUES (1,3),(3,2),(3,4),(4,3);

INSERT INTO suggestion (user_id, category, title, content, priority, status, audit_result, auditor_id, audit_time) VALUES
(3, '设施', '图书馆自习室空调温度过低', '近期图书馆三楼自习室空调温度设置过低，很多同学反映需要穿外套才能学习，建议适当调高温度或提供毯子。', 'NORMAL', 'APPROVED', '已采纳', 1, NOW()),
(4, '教学', '希望增加Python编程选修课', '计算机相关专业同学对Python需求较大，建议下学期增设Python数据分析选修课。', 'HIGH', 'PENDING', NULL, NULL, NULL),
(3, '服务', '食堂增设清真窗口', '部分少数民族同学希望食堂能增设清真餐饮窗口，满足饮食需求。', 'NORMAL', 'PROCESSING', '处理中', 1, NOW()),
(2, '网络', '宿舍区WiFi信号不稳定', '东区宿舍WiFi在晚高峰时段经常断连，影响在线学习和视频会议。', 'HIGH', 'COMPLETED', '已完成', 1, NOW());

INSERT INTO suggestion_process (suggestion_id, operator_id, action, description) VALUES
(1, 3, 'SUBMIT', '提交建议'),
(1, 1, 'APPROVED', '建议合理，已转后勤部门处理'),
(3, 3, 'SUBMIT', '提交建议'),
(3, 1, 'PROCESSING', '已联系食堂管理部门'),
(4, 2, 'SUBMIT', '提交建议'),
(4, 1, 'COMPLETED', '网络中心已完成设备升级');

INSERT INTO notice (title, content, publisher_id, is_top, status) VALUES
('关于2024年春季学期选课通知', '各位同学：2024年春季学期选课系统将于3月1日上午8:00开放，请同学们及时登录教务系统进行选课。选课时间为3月1日-3月5日，逾期不予补选。', 1, 1, 1),
('校园网络安全宣传周活动', '为提升师生网络安全意识，学校将于3月10日-16日开展网络安全宣传周活动，包括讲座、竞赛和展览等多种形式，欢迎参与。', 1, 0, 1),
('图书馆延长开放时间通知', '期末复习期间（6月1日-6月20日），图书馆开放时间延长至晚上11:00，请同学们合理安排学习时间。', 1, 0, 1);

INSERT INTO private_message (sender_id, receiver_id, content, is_read) VALUES
(3, 2, '张老师您好，想请教一下高数复习的问题', 1),
(2, 3, '你好，有什么问题尽管问', 1),
(3, 2, '关于级数收敛那部分，有没有推荐的习题？', 1),
(2, 3, '推荐《高等数学辅导》第三章的习题，重点做例题', 0),
(4, 3, '同学你好，你的Vue3帖子写得很好', 1),
(3, 4, '谢谢！有问题可以一起讨论', 0);

INSERT INTO system_log (user_id, operation, method, request_url, ip) VALUES
(1, '用户登录', 'POST', '/api/auth/login', '127.0.0.1'),
(2, '发布帖子', 'POST', '/api/posts', '192.168.1.100'),
(3, '提交建议', 'POST', '/api/suggestions', '192.168.1.101'),
(1, '审核建议', 'PUT', '/api/suggestions/1/audit', '127.0.0.1'),
(4, '发表评论', 'POST', '/api/posts/3/comments', '192.168.1.102');

INSERT INTO sys_setting (setting_key, setting_value, description) VALUES
('site_name', '高校智慧互动社区', '站点名称'),
('site_description', '面向高校师生的智慧互动交流平台', '站点描述'),
('allow_register', 'true', '是否允许注册'),
('post_audit', 'false', '发帖是否需要审核');

INSERT INTO sensitive_word (word, status) VALUES ('违禁词', 1), ('广告', 1), ('诈骗', 1);
