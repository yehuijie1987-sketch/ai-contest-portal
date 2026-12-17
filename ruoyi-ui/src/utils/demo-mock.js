// 演示模式 mock 数据：静态发布到 Pages 时拦截 API 返回样例数据，界面/流程完整可看
const STAGES = [
  { stageId: 100, stageName: '报名确认', stageCode: 'register', startTime: '2026-11-01 00:00:00', endTime: '2026-11-20 23:59:59', sortOrder: 1, status: '0', description: '注册账号并确认参赛信息。' },
  { stageId: 101, stageName: '作品投稿', stageCode: 'submit', startTime: '2026-11-15 00:00:00', endTime: '2026-12-01 23:59:59', sortOrder: 2, status: '0', description: '填写动态报名表单，提交作品与过程材料。' },
  { stageId: 102, stageName: '大众投票', stageCode: 'vote', startTime: '2026-12-02 00:00:00', endTime: '2026-12-20 23:59:59', sortOrder: 3, status: '0', description: '每人每作品限投一票，可撤回。' },
  { stageId: 103, stageName: '专家评审', stageCode: 'review', startTime: '2026-12-21 00:00:00', endTime: '2026-12-31 23:59:59', sortOrder: 4, status: '0', description: '专家分组盲评，A赛道5维/B赛道6维。' },
  { stageId: 104, stageName: '成绩公示', stageCode: 'publicity', startTime: '2027-01-01 00:00:00', endTime: '2027-01-15 23:59:59', sortOrder: 5, status: '0', description: '获奖结果公示。' }
]
const WORKS = [
  { projectId: 1, projectName: '基于大模型的校园智能问答助手', shareCode: 'A1B2C3D4', track: 'A', direction: 'AI应用', leaderName: '张明', leaderNo: '2026001', teacherName: '李老师', summary: '面向校园场景的智能问答助手，基于大模型微调，支持课程答疑、校园导航、办事指引。', demoUrl: 'https://example.com/demo1', materialUrl: 'https://example.com/mat1', voteCount: 128, favoriteCount: 36, viewCount: 1520, status: 'awarded', shelfStatus: '1', reviewStatus: 'normal', finalScore: 92.5, submitTime: '2026-11-28 10:00:00', formData: '{"work_type":"app","ai_tools":["qwen"],"innovation":"校园场景深度定制"}' },
  { projectId: 2, projectName: '农田病虫害图像识别系统', shareCode: 'E5F6G7H8', track: 'B', direction: '智慧农业', leaderName: '李华', leaderNo: '2026002', teacherName: '王老师', summary: '基于深度学习的农田病虫害识别，手机拍照即可诊断，准确率95%。', demoUrl: 'https://example.com/demo2', materialUrl: 'https://example.com/mat2', voteCount: 96, favoriteCount: 28, viewCount: 1180, status: 'shortlisted', shelfStatus: '1', reviewStatus: 'normal', finalScore: 88.0, submitTime: '2026-11-27 14:00:00', formData: '{"work_type":"app","ai_tools":["paddle"],"innovation":"轻量化移动端识别"}' },
  { projectId: 3, projectName: 'AI 辅助个性化学习规划平台', shareCode: 'I9J0K1L2', track: 'A', direction: 'AI应用', leaderName: '王芳', leaderNo: '2026003', teacherName: '张老师', summary: '根据学习数据生成个性化学习路径，AI 推荐练习与资源。', demoUrl: 'https://example.com/demo3', materialUrl: '', voteCount: 87, favoriteCount: 22, viewCount: 980, status: 'shortlisted', shelfStatus: '1', reviewStatus: 'normal', finalScore: 85.5, submitTime: '2026-11-26 09:00:00', formData: '{"work_type":"app","ai_tools":["qwen"],"innovation":"自适应学习路径"}' },
  { projectId: 4, projectName: '智能温室环境监控与预警', shareCode: 'M3N4O5P6', track: 'B', direction: '智慧农业', leaderName: '赵强', leaderNo: '2026004', teacherName: '赵老师', summary: '物联网+AI 监控温室温湿度光照，异常自动预警调控。', demoUrl: 'https://example.com/demo4', materialUrl: 'https://example.com/mat4', voteCount: 73, favoriteCount: 18, viewCount: 860, status: 'reviewing', shelfStatus: '1', reviewStatus: 'normal', finalScore: null, submitTime: '2026-11-25 16:00:00', formData: '{"work_type":"iot","ai_tools":["tf"],"innovation":"多传感器融合预警"}' },
  { projectId: 5, projectName: '校园二手书智能推荐', shareCode: 'Q7R8S9T0', track: 'A', direction: 'AI应用', leaderName: '刘洋', leaderNo: '2026005', teacherName: '李老师', summary: '基于兴趣与课程的二手书智能推荐与匹配。', demoUrl: 'https://example.com/demo5', materialUrl: '', voteCount: 65, favoriteCount: 15, viewCount: 720, status: 'reviewing', shelfStatus: '1', reviewStatus: 'normal', finalScore: null, submitTime: '2026-11-24 11:00:00', formData: '{"work_type":"app","ai_tools":["qwen"],"innovation":"课程关联推荐"}' },
  { projectId: 6, projectName: '作物生长态势遥感分析', shareCode: 'U1V2W3X4', track: 'B', direction: '智慧农业', leaderName: '陈静', leaderNo: '2026006', teacherName: '王老师', summary: '卫星遥感+AI 分析作物长势，估产与灾害评估。', demoUrl: 'https://example.com/demo6', materialUrl: 'https://example.com/mat6', voteCount: 58, favoriteCount: 12, viewCount: 640, status: 'submitted', shelfStatus: '1', reviewStatus: 'normal', finalScore: null, submitTime: '2026-11-23 10:00:00', formData: '{"work_type":"data","ai_tools":["pytorch"],"innovation":"多时相遥感融合"}' },
  { projectId: 7, projectName: 'AI 心理健康陪伴机器人', shareCode: 'Y5Z6A7B8', track: 'A', direction: 'AI应用', leaderName: '杨帆', leaderNo: '2026007', teacherName: '陈老师', summary: '面向大学生的心理陪伴对话机器人，情绪识别与疏导。', demoUrl: 'https://example.com/demo7', materialUrl: '', voteCount: 52, favoriteCount: 14, viewCount: 580, status: 'submitted', shelfStatus: '1', reviewStatus: 'normal', finalScore: null, submitTime: '2026-11-22 15:00:00', formData: '{"work_type":"app","ai_tools":["qwen"],"innovation":"情绪识别疏导"}' },
  { projectId: 8, projectName: '智能灌溉决策支持系统', shareCode: 'C9D0E1F2', track: 'B', direction: '智慧农业', leaderName: '周涛', leaderNo: '2026008', teacherName: '赵老师', summary: '结合土壤墒情与天气预报的 AI 灌溉决策。', demoUrl: 'https://example.com/demo8', materialUrl: 'https://example.com/mat8', voteCount: 47, favoriteCount: 10, viewCount: 500, status: 'submitted', shelfStatus: '1', reviewStatus: 'normal', finalScore: null, submitTime: '2026-11-21 09:00:00', formData: '{"work_type":"iot","ai_tools":["sklearn"],"innovation":"墒情天气融合决策"}' }
]
const NOTICES = [
  { noticeId: 1, noticeTitle: '关于举办河北农业大学首届人工智能创新大赛的通知', createTime: '2026-11-01 09:00:00' },
  { noticeId: 2, noticeTitle: '作品投稿通道已开启，12 月 1 日截止', createTime: '2026-11-15 09:00:00' },
  { noticeId: 3, noticeTitle: '大众投票即将启动，为喜爱的作品助力', createTime: '2026-11-20 09:00:00' },
  { noticeId: 4, noticeTitle: '参赛指南与评审规则正式发布', createTime: '2026-11-10 09:00:00' }
]
const AWARDS = [
  { awardId: 1, awardName: '一等奖', awardLevel: '1', track: 'ALL', quota: 2, description: '总分排名前2', sortOrder: 1, status: '0' },
  { awardId: 2, awardName: '二等奖', awardLevel: '2', track: 'ALL', quota: 4, description: '', sortOrder: 2, status: '0' },
  { awardId: 3, awardName: '三等奖', awardLevel: '3', track: 'ALL', quota: 6, description: '', sortOrder: 3, status: '0' },
  { awardId: 4, awardName: '优秀奖', awardLevel: '4', track: 'ALL', quota: 10, description: '', sortOrder: 4, status: '0' },
  { awardId: 5, awardName: '最佳人气奖', awardLevel: '5', track: 'ALL', quota: 1, description: '投票榜第一', sortOrder: 5, status: '0' },
  { awardId: 6, awardName: '最佳创意奖', awardLevel: '5', track: 'A', quota: 1, description: '', sortOrder: 6, status: '0' },
  { awardId: 7, awardName: '最佳应用奖', awardLevel: '5', track: 'B', quota: 1, description: '', sortOrder: 7, status: '0' },
  { awardId: 8, awardName: '优秀组织奖', awardLevel: '6', track: 'ALL', quota: 3, description: '', sortOrder: 8, status: '0' }
]
const FORM_FIELDS = [
  { fieldId: 1, fieldKey: 'work_type', fieldLabel: '作品类型', fieldType: 'radio', required: '1', track: 'ALL', sortOrder: 1, status: '0', options: [{ optionValue: 'app', optionLabel: '应用工具' }, { optionValue: 'video', optionLabel: '音视频' }, { optionValue: 'data', optionLabel: '数据分析' }, { optionValue: 'iot', optionLabel: '智能硬件' }] },
  { fieldId: 2, fieldKey: 'ai_tools', fieldLabel: '使用的AI工具', fieldType: 'checkbox', required: '1', track: 'ALL', sortOrder: 2, status: '0', options: [{ optionValue: 'qwen', optionLabel: '通义千问' }, { optionValue: 'paddle', optionLabel: '飞桨' }, { optionValue: 'pytorch', optionLabel: 'PyTorch' }, { optionValue: 'tf', optionLabel: 'TensorFlow' }, { optionValue: 'sklearn', optionLabel: 'Scikit-learn' }] },
  { fieldId: 3, fieldKey: 'innovation', fieldLabel: '创新点说明', fieldType: 'textarea', required: '1', track: 'ALL', sortOrder: 3, status: '0', options: [] },
  { fieldId: 4, fieldKey: 'prompt_record', fieldLabel: '提示词与迭代记录', fieldType: 'textarea', required: '0', track: 'ALL', sortOrder: 4, status: '0', options: [] }
]
const PODCASTS = [
  { podcastId: 1, title: '大赛启动 · 校长寄语', description: '首届 AI 创新大赛启动致辞', audioUrl: '', duration: 180, playCount: 320, coverUrl: '', publishStatus: '1', favorited: false },
  { podcastId: 2, title: 'AI 创作方法论 · 提示词工程', description: '如何写好提示词', audioUrl: '', duration: 420, playCount: 256, coverUrl: '', publishStatus: '1', favorited: false },
  { podcastId: 3, title: '优秀作品分享 · 智能问答助手', description: '一等奖团队分享', audioUrl: '', duration: 360, playCount: 198, coverUrl: '', publishStatus: '1', favorited: false }
]
const ranking = WORKS.map((w, i) => ({ rank: i + 1, projectId: w.projectId, projectName: w.projectName, leaderName: w.leaderName, track: w.track, coverUrl: w.coverUrl, shareCode: w.shareCode, voteCount: w.voteCount }))
const ok = (data) => ({ code: 200, msg: '操作成功', data })
const okRows = (rows) => ({ code: 200, msg: '查询成功', rows, total: rows.length })

// 演示版动态路由菜单树（getRouters），让管理端菜单/快捷链接可用
const DEMO_ROUTERS = [
  {
    name: 'Contest', path: '/contest', hidden: false, redirect: 'noRedirect', component: 'Layout', alwaysShow: true,
    meta: { title: '大赛管理', icon: 'education', noCache: false },
    children: [
      { name: 'Stage', path: 'stage', hidden: false, component: 'contest/stage/index', meta: { title: '赛程管理', icon: 'time', noCache: false } },
      { name: 'Project', path: 'project', hidden: false, component: 'contest/project/index', meta: { title: '作品管理', icon: 'form', noCache: false } },
      { name: 'Vote', path: 'vote', hidden: false, component: 'contest/vote/index', meta: { title: '投票管理', icon: 'star', noCache: false } },
      { name: 'Podcast', path: 'podcast', hidden: false, component: 'contest/podcast/index', meta: { title: '播客管理', icon: 'sound', noCache: false } },
      { name: 'Awards', path: 'awards', hidden: false, component: 'contest/awards/index', meta: { title: '奖项配置', icon: 'trophy', noCache: false } },
      { name: 'Result', path: 'result', hidden: false, component: 'contest/result/index', meta: { title: '获奖公示', icon: 'list', noCache: false } },
      { name: 'Form', path: 'form', hidden: false, component: 'contest/form/index', meta: { title: '表单配置', icon: 'edit', noCache: false } },
      {
        name: 'Review', path: 'review', hidden: false, redirect: 'noRedirect', component: 'ParentView', alwaysShow: true,
        meta: { title: '评审管理', icon: 'peoples', noCache: false },
        children: [
          { name: 'Expert', path: 'expert', hidden: false, component: 'contest/review/expert', meta: { title: '专家分组', icon: 'user', noCache: false } },
          { name: 'Assign', path: 'assign', hidden: false, component: 'contest/review/assign', meta: { title: '作品分配', icon: 'tree', noCache: false } },
          { name: 'Board', path: 'board', hidden: false, component: 'contest/review/board', meta: { title: '评审看板', icon: 'chart', noCache: false } }
        ]
      }
    ]
  },
  {
    name: 'System', path: '/system', hidden: false, redirect: 'noRedirect', component: 'Layout', alwaysShow: true,
    meta: { title: '系统管理', icon: 'system', noCache: false },
    children: [
      { name: 'User', path: 'user', hidden: false, component: 'system/user/index', meta: { title: '用户管理', icon: 'user', noCache: false } },
      { name: 'Role', path: 'role', hidden: false, component: 'system/role/index', meta: { title: '角色管理', icon: 'peoples', noCache: false } },
      { name: 'Menu', path: 'menu', hidden: false, component: 'system/menu/index', meta: { title: '菜单管理', icon: 'tree-table', noCache: false } },
      { name: 'Notice', path: 'notice', hidden: false, component: 'system/notice/index', meta: { title: '通知公告', icon: 'message', noCache: false } }
    ]
  }
]

export function demoMock(config) {
  const url = (config.url || '').split('?')[0]
  const m = config.method || 'get'
  const has = (s) => url.indexOf(s) >= 0
  // 认证
  if (has('/login')) return ok('demo-token-xxxx')
  if (has('/captchaImage')) return { code: 200, captchaEnabled: false }
  if (has('/register')) return ok(null)
  if (has('/getInfo')) return { code: 200, user: { userId: 1, userName: 'admin', nickName: '管理员', admin: true }, roles: ['admin'], permissions: ['*:*:*'] }
  if (has('/getRouters')) return ok(DEMO_ROUTERS)
  if (has('/logout')) return ok(null)
  // 公开门户
  if (has('/portal/registration')) return ok({ schoolName: '演示高校', contestName: 'AI 创新大赛', mode: 'self', open: true, submitOpen: true })
  if (has('/portal/home')) return ok({ stats: { total: 8, submitted: 8, shortlisted: 2, awarded: 1 }, stages: STAGES, currentStage: STAGES[1], notices: NOTICES, ranking: ranking.slice(0, 10) })
  if (has('/portal/stages')) return ok(STAGES)
  if (has('/portal/ranking')) return ok(ranking)
  if (has('/portal/awards')) return ok(AWARDS)
  if (has('/portal/publicity')) return ok({ awards: AWARDS, results: [{ resultId: 1, projectId: 1, projectName: WORKS[0].projectName, leaderName: '张明', track: 'A', awardName: '一等奖', finalScore: 92.5, rankNo: 1, publicityStatus: '1' }, { resultId: 2, projectId: 2, projectName: WORKS[1].projectName, leaderName: '李华', track: 'B', awardName: '二等奖', finalScore: 88.0, rankNo: 2, publicityStatus: '1' }] })
  if (has('/portal/podcast/play')) return ok(null)
  if (has('/portal/podcast')) return ok(PODCASTS)
  if (has('/portal/form/schema')) return ok(FORM_FIELDS)
  if (/\/portal\/works\/s\//.test(url)) return ok(WORKS[0])
  if (/\/portal\/works\/\d+/.test(url)) { const id = Number(url.split('/').pop()); return ok(WORKS.find(w => w.projectId === id) || WORKS[0]) }
  if (has('/portal/works')) return okRows(WORKS)
  // 用户端
  if (has('/portal/user/confirm')) return ok({ confirmStatus: '0', realName: '演示用户', studentNo: '2026000', college: '信息学院', phone: '13800000000' })
  if (has('/portal/user/my-works')) return okRows(WORKS.slice(0, 2))
  if (has('/portal/user/materials')) return ok([{ materialId: 1, materialName: '过程记录', fileUrl: 'https://example.com/doc.pdf', fileType: 'pdf' }])
  if (has('/portal/user/favorites')) return ok(WORKS.slice(0, 2))
  if (has('/portal/user/vote/myStatus')) return ok({ totalLimit: 10, dailyLimit: 5, totalUsed: 1, dailyUsed: 1, votedProjectIds: [1], voteStageActive: true })
  if (has('/portal/user/vote')) return ok({ voteCount: 129, totalUsed: 2, dailyUsed: 2 })
  if (has('/portal/user/favorite')) return ok(true)
  if (has('/portal/user/project/submit')) return ok(null)
  if (has('/portal/user/project')) return ok({ projectId: 9, status: 'draft', shareCode: 'NEW12345' })
  if (has('/portal/user/material')) return ok(null)
  // 专家
  if (has('/portal/expert/me')) return ok({ expertId: 1, realName: '演示专家', groupName: '第1组', category: '校内' })
  if (has('/portal/expert/my-works')) return ok(WORKS.slice(0, 3))
  if (has('/portal/expert/score')) return ok(null)
  if (has('/portal/expert/work')) return ok(WORKS[0])
  if (has('/portal/review/config')) return ok({ track: 'A', totalMax: 100, dimensions: [{ name: '主题契合与价值引领', max: 20, desc: '紧扣主题', ev: 'work', bands: [] }, { name: '创意与艺术表现', max: 25, desc: '立意新颖', ev: 'work', bands: [] }, { name: '创作过程清晰', max: 25, desc: '过程清晰', ev: 'material', bands: [] }, { name: '完成度与技术质量', max: 20, desc: '规格达标', ev: 'work', bands: [] }, { name: 'AI伦理与合规', max: 10, desc: '如实声明', ev: 'declare', bands: [] }], deductions: [{ key: 'no_declaration', label: '未作AI声明', points: 20 }, { key: 'no_prompt', label: '缺提示词记录', points: 3 }, { key: 'no_doc', label: '缺说明文档', points: 3 }, { key: 'spec_minor', label: '规格轻微不符', points: 2 }], redlines: ['抄袭剽窃', '内容违法违规', '侵犯他人权益', '数据或结果造假'], bandLabels: ['优秀', '良好', '合格', '待提高'], evLabels: { work: '看作品', material: '看材料', declare: '声明核验' } })
  // 管理端
  if (has('/contest/review/ranking')) return ok(ranking.map(r => ({ project_id: r.projectId, project_name: r.projectName, track: r.track, leader_name: r.leaderName, avg_score: (90 - r.rank * 2).toFixed(2), score_count: 3, score_spread: 5, review_status: 'normal' })))
  if (has('/contest/review/group/list')) return ok([{ groupId: 1, groupName: '第1组', memberCount: 3, workCount: 3 }, { groupId: 2, groupName: '第2组', memberCount: 3, workCount: 3 }])
  if (has('/contest/review/expert/list')) return okRows([{ expertId: 1, realName: '专家甲', userName: '专家甲', category: '校内', unit: '信息学院', groupId: 1, groupName: '第1组' }, { expertId: 2, realName: '专家乙', userName: '专家乙', category: '校外', unit: '河北师大', groupId: 1, groupName: '第1组' }, { expertId: 3, realName: '专家丙', userName: '专家丙', category: '校内', unit: '农学院', groupId: 2, groupName: '第2组' }])
  if (has('/contest/stage/list')) return okRows(STAGES)
  if (has('/contest/project/list')) return okRows(WORKS)
  if (/\/contest\/project\/\d+/.test(url)) return ok({ project: WORKS[0], materials: [], logs: [] })
  if (has('/contest/vote/list')) return okRows([{ voteId: 1, projectId: 1, projectName: WORKS[0].projectName, nickName: '投票人', voteTime: '2026-12-05 10:00:00', status: '0' }])
  if (has('/contest/awards/list')) return okRows(AWARDS)
  if (has('/contest/result/list')) return okRows([{ resultId: 1, projectId: 1, projectName: WORKS[0].projectName, awardName: '一等奖', finalScore: 92.5, rankNo: 1, publicityStatus: '1' }])
  if (has('/contest/podcast/list')) return okRows(PODCASTS)
  if (has('/contest/form/field/list')) return okRows(FORM_FIELDS)
  if (has('/system/user/list')) return okRows([{ userId: 1, userName: 'admin', nickName: '管理员', status: '0' }])
  if (has('/system/notice/list')) return okRows(NOTICES)
  // 默认
  if (m === 'get') return okRows([])
  return ok(null)
}