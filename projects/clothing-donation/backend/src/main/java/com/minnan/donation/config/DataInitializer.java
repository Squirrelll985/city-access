package com.minnan.donation.config;

import com.minnan.donation.domain.*;
import com.minnan.donation.repo.*;
import com.minnan.donation.service.PointsService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

  private final AdminUserRepository adminUserRepository;
  private final DonationUserRepository donationUserRepository;
  private final RecipientUserRepository recipientUserRepository;
  private final PasswordEncoder passwordEncoder;
  private final DonationPointRepository donationPointRepository;
  private final ClothingDonationRepository clothingDonationRepository;
  private final RecipientDemandRepository recipientDemandRepository;
  private final DonationMatchRepository donationMatchRepository;
  private final DestinationRecordRepository destinationRecordRepository;
  private final NoticeRepository noticeRepository;
  private final ReceiptFeedbackRepository receiptFeedbackRepository;
  private final DonationFeedbackRepository donationFeedbackRepository;
  private final RedeemItemRepository redeemItemRepository;
  private final PointsService pointsService;

  private static final String PHOTO_PANTS =
      "[\"https://picsum.photos/seed/mn-pants1/480/360\",\"https://picsum.photos/seed/mn-pants2/480/360\"]";
  private static final String PHOTO_HOODIE =
      "[\"https://picsum.photos/seed/mn-hoodie/480/360\",\"https://images.unsplash.com/photo-1556821840-3a63f95609a7?w=480&q=80\"]";
  private static final String PHOTO_COAT =
      "[\"https://images.unsplash.com/photo-1539533018447-63fcce2678e3?w=480&q=80\",\"https://picsum.photos/seed/mn-coat2/480/360\"]";
  private static final String PHOTO_TEE =
      "[\"https://images.unsplash.com/photo-1576566588028-4147f3842f27?w=480&q=80\",\"https://picsum.photos/seed/mn-tee/480/360\",\"https://picsum.photos/seed/mn-tee2/480/360\"]";
  private static final String PHOTO_KIDS =
      "[\"https://images.unsplash.com/photo-1503454537195-1dcabb73ffb9?w=480&q=80\",\"https://picsum.photos/seed/mn-kids/480/360\"]";
  private static final String PHOTO_SPORT =
      "[\"https://images.unsplash.com/photo-1515886657613-9f3515b0c78f?w=480&q=80\",\"https://picsum.photos/seed/mn-sport/480/360\"]";

  private static final String ADMIN_BASELINE_REMARK_TAG = "基线演示（管理员统计）";

  @Override
  @Transactional
  public void run(String... args) {
    ensureAdmin();
    enrichAdminProfile();
    ensureInstitutionAccounts();
    if (donationUserRepository.findByUsername("demo_student").isEmpty()) {
      seedDemo();
    }
    backfillEmptyDonationPhotos();
    seedDonationFeedback();
    ensureAdminBaselineData();
    ensureRedeemCatalog();
    pointsService.reconcileBatchesFromLedgerIfNeeded();
    pointsService.backfillMissingDonationPoints();
  }

  private void ensureRedeemCatalog() {
    if (redeemItemRepository.count() > 0) {
      return;
    }
    redeemItemRepository.save(
        redeemItem("公益帆布袋", "校园文创纪念品，请于团委办公室凭兑换记录领取。", 200, 500, 1));
    redeemItemRepository.save(
        redeemItem("定制保温随行杯", "公益活动限量款，数量有限。", 350, 120, 2));
    redeemItemRepository.save(
        redeemItem("电子荣誉证书", "审核后五个工作日内发至预留邮箱。", 100, null, 3));
    redeemItemRepository.save(
        redeemItem(
            "志愿公益积分认定",
            "凭兑换记录向学院团委申请第二课堂/志愿服务时长认定（具体以学院规则为准）。",
            500,
            40,
            4));
  }

  private static RedeemItem redeemItem(
      String name, String description, int costPoints, Integer stock, int sortOrder) {
    RedeemItem i = new RedeemItem();
    i.setName(name);
    i.setDescription(description);
    i.setCostPoints(costPoints);
    i.setStock(stock);
    i.setEnabled(true);
    i.setSortOrder(sortOrder);
    return i;
  }

  private void enrichAdminProfile() {
    adminUserRepository
        .findByUsername("admin")
        .ifPresent(
            a -> {
              boolean changed = false;
              if (a.getNickname() == null || a.getNickname().isBlank()) {
                a.setNickname("管理员");
                changed = true;
              }
              if (a.getGender() == null || a.getGender().isBlank()) {
                a.setGender("男");
                changed = true;
              }
              if (a.getPhone() == null || a.getPhone().isBlank()) {
                a.setPhone("00000138000");
                changed = true;
              }
              if (a.getEmail() == null || a.getEmail().isBlank()) {
                a.setEmail("admin@example.com");
                changed = true;
              }
              if (changed) {
                adminUserRepository.save(a);
              }
            });
  }

  private void seedDonationFeedback() {
    if (donationFeedbackRepository.count() > 0) {
      return;
    }
    donationUserRepository
        .findByUsername("demo_student")
        .ifPresent(
            u -> {
              DonationFeedback f = new DonationFeedback();
              f.setUserId(u.getId());
              f.setAuthorRole(UserRole.USER);
              f.setContent("捐赠点指引清晰，工作人员态度很好，希望增加周末开放时间。");
              f.setRating(5);
              f.setCreateTime(LocalDateTime.now().minusDays(3));
              donationFeedbackRepository.save(f);
            });
    donationUserRepository
        .findByUsername("demo_student2")
        .ifPresent(
            u -> {
              DonationFeedback f = new DonationFeedback();
              f.setUserId(u.getId());
              f.setAuthorRole(UserRole.USER);
              f.setContent("建议在系统里能直接看到物流节点更新，总体满意。");
              f.setRating(4);
              f.setCreateTime(LocalDateTime.now().minusDays(1));
              donationFeedbackRepository.save(f);
            });
    donationUserRepository
        .findByUsername("demo_teacher")
        .ifPresent(
            u -> {
              DonationFeedback f = new DonationFeedback();
              f.setUserId(u.getId());
              f.setAuthorRole(UserRole.USER);
              f.setContent("公益流程规范，对接到山区学校反馈及时。");
              f.setRating(5);
              f.setCreateTime(LocalDateTime.now().minusHours(8));
              donationFeedbackRepository.save(f);
            });
  }

  private void ensureAdminBaselineData() {
    if (clothingDonationRepository.existsByRemarkContaining(ADMIN_BASELINE_REMARK_TAG)) {
      return;
    }
    AdminUser admin = adminUserRepository.findByUsername("admin").orElse(null);
    if (admin == null) {
      return;
    }
    List<DonationPoint> pts = donationPointRepository.findAll();
    if (pts.isEmpty()) {
      return;
    }
    List<DonationUser> donors = donationUserRepository.findAll();
    if (donors.isEmpty()) {
      return;
    }
    DonationPoint p0 = pts.get(0);
    Long adminId = admin.getId();
    String remark = "演示数据自动生成｜" + ADMIN_BASELINE_REMARK_TAG;

    record SeedRow(String type, int qty, String cond, AuditStatus audit, int daysAgo) {}

    List<SeedRow> rows =
        List.of(
            new SeedRow("围巾手套", 24, "九成新", AuditStatus.APPROVED, 0),
            new SeedRow("棉被枕芯", 3, "八成新", AuditStatus.APPROVED, 1),
            new SeedRow("校服套装", 15, "八成新", AuditStatus.PENDING, 2),
            new SeedRow("连衣裙", 5, "九成新", AuditStatus.APPROVED, 3),
            new SeedRow("牛仔裤", 12, "八成新", AuditStatus.APPROVED, 4),
            new SeedRow("羽绒服", 7, "污渍较多", AuditStatus.REJECTED, 5),
            new SeedRow("针织帽", 30, "全新", AuditStatus.APPROVED, 6),
            new SeedRow("运动鞋", 4, "七成新", AuditStatus.APPROVED, 7),
            new SeedRow("毛衣", 14, "八成新", AuditStatus.APPROVED, 8),
            new SeedRow("衬衫", 22, "九成新", AuditStatus.APPROVED, 9),
            new SeedRow("工装裤", 9, "八成新", AuditStatus.PENDING, 11),
            new SeedRow("防晒衣", 11, "九成新", AuditStatus.APPROVED, 13),
            new SeedRow("双肩背包", 3, "八成新", AuditStatus.APPROVED, 15),
            new SeedRow("婴儿抱被", 6, "全新", AuditStatus.APPROVED, 18),
            new SeedRow("老年马甲", 18, "九成新", AuditStatus.APPROVED, 22),
            new SeedRow("体能训练服", 10, "八成新", AuditStatus.APPROVED, 27));

    List<ClothingDonation> saved = new ArrayList<>();
    int donorIdx = 0;
    for (SeedRow r : rows) {
      DonationUser donor = donors.get(donorIdx % donors.size());
      donorIdx++;
      ClothingDonation d = new ClothingDonation();
      d.setDonorUserId(donor.getId());
      d.setPointId(p0.getId());
      d.setClothingType(r.type());
      d.setQuantity(r.qty());
      d.setItemCondition(r.cond());
      d.setRemark(remark);
      d.setAuditStatus(r.audit());
      if (r.audit() != AuditStatus.PENDING) {
        d.setAuditorId(adminId);
        d.setAuditTime(LocalDateTime.now().minusDays(r.daysAgo() + 1L).withHour(15));
        d.setAuditRemark(
            r.audit() == AuditStatus.REJECTED ? "成色未达本次公益标准" : "资料合规，准予通过");
      }
      d.setPhotoUrls(
          "[\"https://picsum.photos/seed/baseline-"
              + r.type()
              + "-1/480/360\",\"https://picsum.photos/seed/baseline-"
              + r.type()
              + "-2/480/360\"]");
      LocalDateTime created =
          LocalDateTime.now().minusDays(r.daysAgo()).withHour(10 + (donorIdx % 6)).withMinute(0);
      d.setCreateTime(created);
      saved.add(clothingDonationRepository.save(d));
    }

    int destMonth = 0;
    LocalDate destAnchor = LocalDate.now().withDayOfMonth(1).minusMonths(11);
    for (ClothingDonation d : saved) {
      if (d.getAuditStatus() != AuditStatus.APPROVED) {
        continue;
      }
      LocalDate day =
          destAnchor
              .plusMonths(destMonth % 12)
              .plusDays(Math.min(25L, 3L + destMonth * 2L));
      LocalDateTime nodeTime = day.atTime(10 + destMonth % 8, (destMonth * 11) % 55);
      saveDest(
          d.getId(),
          List.of("分站接收", "消毒分拣", "装箱发运").get(destMonth % 3),
          "公益仓储中心 · 基线批次节点 " + (destMonth + 1),
          "系统自动生成的管理员端统计演示节点",
          adminId,
          nodeTime);
      destMonth++;
    }

    List<ClothingDonation> baselineApprovedUnmatched =
        clothingDonationRepository.findApprovedUnmatched().stream()
            .filter(
                x ->
                    x.getRemark() != null
                        && x.getRemark().contains(ADMIN_BASELINE_REMARK_TAG))
            .limit(2)
            .toList();
    List<RecipientDemand> freeDemands =
        new ArrayList<>(
            recipientDemandRepository.findApprovedForMatching().stream()
                .filter(d -> donationMatchRepository.findByDemandId(d.getId()).isEmpty())
                .limit(2)
                .toList());
    if (baselineApprovedUnmatched.size() > freeDemands.size()) {
      recipientUserRepository.findAll().stream()
          .findFirst()
          .ifPresent(
              rec -> {
                RecipientDemand nd =
                    recipientDemandRepository.save(
                        baselineRecipientDemand(rec.getId(), adminId));
                freeDemands.add(nd);
              });
    }
    for (int i = 0; i < Math.min(baselineApprovedUnmatched.size(), freeDemands.size()); i++) {
      DonationMatch m =
          match(
              baselineApprovedUnmatched.get(i).getId(),
              freeDemands.get(i).getId(),
              adminId,
              i == 0 ? MatchStatus.CONFIRMED : MatchStatus.PENDING);
      m.setMatchTime(LocalDateTime.now().minusDays(5 - i));
      donationMatchRepository.save(m);
    }

    noticeRepository.save(
        notice(
            adminId,
            "关于捐赠点冬季延时的通知",
            "寒潮期间体育馆副馆临收点每周增加周日傍晚时段，具体以现场公告为准；预约请提前在系统提交。",
            "SYSTEM"));
    noticeRepository.save(
        notice(
            adminId,
            "「衣旧情深」志愿招募",
            "欢迎加入衣物分拣与消毒志愿岗，服务时长可计入第二课堂；报名方式：团委公众号或致电0595-XXXX。",
            "ACTIVITY"));

    seedBaselineAdminFeedback(donors, adminId);
  }

  private RecipientDemand baselineRecipientDemand(Long recipientUserId, Long adminId) {
    RecipientDemand d = new RecipientDemand();
    d.setRecipientUserId(recipientUserId);
    d.setClothingType("春秋外套（基线需求）");
    d.setQuantity(40);
    d.setTargetGroup("乡村小学寄宿生");
    d.setReceiveAddress("基线演示用收件地址");
    d.setRemark("演示数据｜" + ADMIN_BASELINE_REMARK_TAG);
    d.setAuditStatus(AuditStatus.APPROVED);
    d.setAuditorId(adminId);
    d.setAuditTime(LocalDateTime.now().minusDays(4));
    d.setAuditRemark("基线批次自动核准");
    return d;
  }

  private void seedBaselineAdminFeedback(List<DonationUser> donors, Long adminId) {
    if (donors.isEmpty()) {
      return;
    }
    String[] contents = {
      "线上登记很方便，希望能增加批量预约。",
      "工作人员很耐心，排队时间略长但整体满意。",
      "第一次捐赠，流程说明清晰。",
      "建议和学院团委联动宣传，让更多同学参与。"
    };
    int[] ratings = {4, 5, 5, 4};
    for (int i = 0; i < contents.length; i++) {
      DonationFeedback f = new DonationFeedback();
      f.setUserId(donors.get(i % donors.size()).getId());
      f.setAuthorRole(UserRole.USER);
      f.setContent(contents[i]);
      f.setRating(ratings[i]);
      f.setCreateTime(LocalDateTime.now().minusDays(10 - i).withHour(16));
      if (i == 1) {
        f.setAdminId(adminId);
        f.setAdminReply("感谢反馈，高峰期已增开两个登记窗口。");
        f.setReplyTime(LocalDateTime.now().minusDays(8).withHour(11));
      }
      donationFeedbackRepository.save(f);
    }
  }

  private void ensureInstitutionAccounts() {
    if (recipientUserRepository.findByUsername("campus_aid").isEmpty()) {
      recipientUserRepository.save(
          recipient("campus_aid", "123456", "校地合作联络员", "0595-88880001", "校地合作公益服务站"));
    }
  }

  private void backfillEmptyDonationPhotos() {
    for (ClothingDonation d : clothingDonationRepository.findAll()) {
      if (d.getPhotoUrls() != null && !d.getPhotoUrls().isBlank()) {
        continue;
      }
      if (d.getRemark() == null || !d.getRemark().contains("演示数据")) {
        continue;
      }
      long id = d.getId() != null ? d.getId() : 0L;
      d.setPhotoUrls(
          "[\"https://picsum.photos/seed/auto-donation-"
              + id
              + "-1/480/360\",\"https://picsum.photos/seed/auto-donation-"
              + id
              + "-2/480/360\"]");
      clothingDonationRepository.save(d);
    }
  }

  private void ensureAdmin() {
    if (adminUserRepository.findByUsername("admin").isEmpty()) {
      AdminUser admin = new AdminUser();
      admin.setUsername("admin");
      admin.setPasswordHash(passwordEncoder.encode("admin123"));
      admin.setRealName("管理员");
      admin.setNickname("管理员");
      admin.setGender("男");
      admin.setPhone("00000138000");
      admin.setEmail("admin@example.com");
      admin.setStatus(1);
      adminUserRepository.save(admin);
    }
  }

  private void seedDemo() {
    AdminUser admin = adminUserRepository.findByUsername("admin").orElseThrow();

    addPointIfMissing("体育馆副馆临收点", "体育馆西侧通道", "", "每周六 14:00-17:00");
    addPointIfMissing("教师公寓便民服务点", "教师公寓3号楼架空层", "需提前在系统预约", "按预约时段开放");

    List<DonationPoint> pts = donationPointRepository.findAll();
    if (pts.isEmpty()) {
      DonationPoint d = new DonationPoint();
      d.setName("默认收集点");
      d.setAddress("校内");
      d.setDescription("演示");
      d.setOpenTime("工作日 10:00-18:00");
      d.setEnabled(true);
      donationPointRepository.save(d);
      pts = donationPointRepository.findAll();
    }
    DonationPoint p0 = pts.get(0);

    DonationUser stu =
        donationUserRepository.save(
            donationUser("demo_student", "123456", "张小航", "00000001001"));
    DonationUser stu2 =
        donationUserRepository.save(
            donationUser("demo_student2", "123456", "李思源", "00000001002"));
    DonationUser tch =
        donationUserRepository.save(
            donationUser("demo_teacher", "123456", "王老师", "00000001003"));
    RecipientUser org =
        recipientUserRepository.save(
            recipient("demo_org", "123456", "联络员林女士", "00000002001", "石狮市闽爱公益服务中心"));

    clothingDonationRepository.save(
        donation(
            stu.getId(), p0.getId(), "秋冬长裤", 6, "八成新", AuditStatus.PENDING, null, PHOTO_PANTS));
    clothingDonationRepository.save(
        donation(
            stu2.getId(),
            p0.getId(),
            "加绒卫衣",
            4,
            "九成新",
            AuditStatus.APPROVED,
            admin.getId(),
            PHOTO_HOODIE));
    ClothingDonation c3 =
        clothingDonationRepository.save(
            donation(
                tch.getId(),
                p0.getId(),
                "冬季外套",
                18,
                "全新带吊牌",
                AuditStatus.APPROVED,
                admin.getId(),
                PHOTO_COAT));
    ClothingDonation c4 =
        clothingDonationRepository.save(
            donation(
                stu2.getId(),
                p0.getId(),
                "夏季T恤",
                35,
                "八成新",
                AuditStatus.APPROVED,
                admin.getId(),
                PHOTO_TEE));
    clothingDonationRepository.save(
        donation(
            stu.getId(),
            p0.getId(),
            "童装棉衣套装",
            10,
            "九成新",
            AuditStatus.APPROVED,
            admin.getId(),
            PHOTO_KIDS));
    clothingDonationRepository.save(
        donation(
            tch.getId(),
            p0.getId(),
            "运动外套",
            8,
            "八成新",
            AuditStatus.APPROVED,
            admin.getId(),
            PHOTO_SPORT));

    RecipientDemand dA =
        recipientDemandRepository.save(
            demand(
                org.getId(),
                "冬季御寒外套",
                50,
                "山区寄宿学生",
                "宁德市某乡镇中学收发室",
                AuditStatus.APPROVED,
                admin.getId()));
    recipientDemandRepository.save(
        demand(
            org.getId(),
            "儿童春秋衣物",
            80,
            "留守儿童",
            "泉州市某某村儿童之家",
            AuditStatus.PENDING,
            null));
    RecipientDemand dC =
        recipientDemandRepository.save(
            demand(
                org.getId(),
                "夏季透气上衣",
                120,
                "乡村老人",
                "南安市综合敬老院",
                AuditStatus.APPROVED,
                admin.getId()));

    DonationMatch m1 =
        donationMatchRepository.save(
            match(c3.getId(), dA.getId(), admin.getId(), MatchStatus.CONFIRMED));
    donationMatchRepository.save(match(c4.getId(), dC.getId(), admin.getId(), MatchStatus.PENDING));

    saveDest(c3.getId(), "分站接收", "学生公寓A区收集点", "志愿者完成初检与登记", admin.getId());
    saveDest(c3.getId(), "分拣消毒", "校内公益仓储中心", "分类、紫外消毒与打包", admin.getId());
    saveDest(c3.getId(), "运输途中", "发往宁德途中", "防潮打包完成，物流在途", admin.getId());

    saveDest(c4.getId(), "分站接收", "图书馆一楼服务站", "清点夏季衣物批次", admin.getId());
    saveDest(c4.getId(), "送达受赠点", "南安市综合敬老院", "与院方后勤完成交接", admin.getId());

    noticeRepository.save(
        notice(admin.getId(), "本学期衣物公益周安排", demoNoticeBody1(), "ACTIVITY"));
    noticeRepository.save(
        notice(
            admin.getId(),
            "捐赠衣物清洗与包装小贴士",
            "请尽量清洗干净后折叠打包；贴身衣物若无法消毒可不纳入本次捐赠范围。感谢您的支持！",
            "SYSTEM"));
    noticeRepository.save(
        notice(
            admin.getId(),
            "关于「去向追踪」功能上线的说明",
            "即日起，用户可在「我的捐赠」中查看审核进度、匹配结果及物流节点，全流程信息公开透明。",
            "SYSTEM"));

    ReceiptFeedback fb = new ReceiptFeedback();
    fb.setMatchId(m1.getId());
    fb.setActualQuantity(18);
    fb.setConditionFeedback("成色很好，学校反馈非常满意，感谢捐赠用户。");
    fb.setRecipientUserId(org.getId());
    receiptFeedbackRepository.save(fb);
  }

  private DonationUser donationUser(String username, String rawPwd, String realName, String phone) {
    DonationUser u = new DonationUser();
    u.setUsername(username);
    u.setPasswordHash(passwordEncoder.encode(rawPwd));
    u.setRealName(realName);
    u.setPhone(phone);
    u.setStatus(1);
    u.setPointsBalance(0);
    return u;
  }

  private RecipientUser recipient(
      String username, String rawPwd, String realName, String phone, String orgName) {
    RecipientUser u = new RecipientUser();
    u.setUsername(username);
    u.setPasswordHash(passwordEncoder.encode(rawPwd));
    u.setRealName(realName);
    u.setPhone(phone);
    u.setOrgName(orgName);
    u.setStatus(1);
    return u;
  }

  private void addPointIfMissing(String name, String addr, String desc, String openTime) {
    boolean exists =
        donationPointRepository.findAll().stream().anyMatch(p -> name.equals(p.getName()));
    if (!exists) {
      DonationPoint p = new DonationPoint();
      p.setName(name);
      p.setAddress(addr);
      p.setDescription(desc != null ? desc : "");
      p.setOpenTime(openTime != null ? openTime : "");
      p.setEnabled(true);
      donationPointRepository.save(p);
    }
  }

  private ClothingDonation donation(
      Long donorId,
      Long pointId,
      String type,
      int qty,
      String cond,
      AuditStatus audit,
      Long auditorId,
      String photoUrls) {
    ClothingDonation d = new ClothingDonation();
    d.setDonorUserId(donorId);
    d.setPointId(pointId);
    d.setClothingType(type);
    d.setQuantity(qty);
    d.setItemCondition(cond);
    d.setRemark("演示数据自动生成");
    d.setAuditStatus(audit);
    if (auditorId != null) {
      d.setAuditorId(auditorId);
      d.setAuditTime(LocalDateTime.now().minusDays(1));
      d.setAuditRemark("资料齐全，准予通过");
    }
    if (photoUrls != null && !photoUrls.isBlank()) {
      d.setPhotoUrls(photoUrls);
    }
    return d;
  }

  private RecipientDemand demand(
      Long recipientId,
      String type,
      int qty,
      String group,
      String addr,
      AuditStatus audit,
      Long auditorId) {
    RecipientDemand d = new RecipientDemand();
    d.setRecipientUserId(recipientId);
    d.setClothingType(type);
    d.setQuantity(qty);
    d.setTargetGroup(group);
    d.setReceiveAddress(addr);
    d.setRemark("演示数据");
    d.setAuditStatus(audit);
    if (auditorId != null) {
      d.setAuditorId(auditorId);
      d.setAuditTime(LocalDateTime.now().minusHours(20));
      d.setAuditRemark("机构资质通过核验");
    }
    return d;
  }

  private DonationMatch match(Long donId, Long demId, Long adminId, MatchStatus st) {
    DonationMatch m = new DonationMatch();
    m.setDonationId(donId);
    m.setDemandId(demId);
    m.setAdminId(adminId);
    m.setMatchStatus(st);
    m.setRemark("演示：管理员手工匹配");
    return m;
  }

  private void saveDest(Long donationId, String stage, String loc, String desc, Long op) {
    saveDest(donationId, stage, loc, desc, op, LocalDateTime.now().minusHours(3));
  }

  private void saveDest(
      Long donationId, String stage, String loc, String desc, Long op, LocalDateTime recordTime) {
    DestinationRecord r = new DestinationRecord();
    r.setDonationId(donationId);
    r.setStage(stage);
    r.setLocationInfo(loc);
    r.setDescription(desc);
    r.setOperatorId(op);
    r.setRecordTime(recordTime);
    destinationRecordRepository.save(r);
  }

  private Notice notice(Long pubId, String title, String content, String type) {
    Notice n = new Notice();
    n.setPublisherId(pubId);
    n.setTitle(title);
    n.setContent(content);
    n.setNoticeType(type);
    n.setPublishTime(LocalDateTime.now().minusHours(6));
    return n;
  }

  private String demoNoticeBody1() {
    return """
        本周四至周日，在校园三处捐赠点同步开展「暖冬」衣物征集活动。
        请用户提前预约捐赠时段，线下投递时出示系统登记二维码（现场志愿者协助）。
        咨询电话：0595-XXXXXXX（工作日 9:00-11:30）。
        """;
  }
}
