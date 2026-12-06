export interface Result<T = unknown> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export interface User {
  id: number
  username: string
  nickname: string
  avatar: string
  email: string
  phone: string
  roleType: string
  status: number
  createTime?: string
  roles?: string[]
  permissions?: string[]
}

export interface MenuItem {
  id: number
  parentId: number
  menuName: string
  menuCode: string
  path: string
  component: string
  icon: string
  sort: number
  type: number
  permission: string
  children?: MenuItem[]
}

export interface LoginResult {
  token: string
  user: User
  menus: MenuItem[]
}

export interface Post {
  id: number
  userId: number
  authorName: string
  authorAvatar: string
  categoryId: number
  categoryName: string
  title: string
  content: string
  summary: string
  coverImage: string
  tags: string
  viewCount: number
  likeCount: number
  commentCount: number
  favoriteCount: number
  isTop: number
  isHidden: number
  status: number
  liked: boolean
  favorited: boolean
  createTime: string
  updateTime: string
}

export interface Comment {
  id: number
  postId: number
  userId: number
  authorName: string
  authorAvatar: string
  parentId: number
  content: string
  likeCount: number
  createTime: string
  replies?: Comment[]
}

export interface Notice {
  id: number
  title: string
  content: string
  summary: string
  coverImage: string
  publisherId: number
  publisherName: string
  isTop: number
  status: number
  createTime: string
}

export interface Suggestion {
  id: number
  userId: number
  userName: string
  category: string
  title: string
  content: string
  priority: string
  status: string
  auditResult: string
  auditRemark: string
  auditorId: number
  auditorName: string
  auditTime: string
  createTime: string
  processes?: ProcessRecord[]
}

export interface ProcessRecord {
  id: number
  action: string
  description: string
  operatorName: string
  createTime: string
}

export interface Message {
  id: number
  senderId: number
  receiverId: number
  senderName: string
  senderAvatar: string
  content: string
  isRead: number
  isSelf: boolean
  createTime: string
}

export interface Conversation {
  userId: number
  nickname: string
  avatar: string
  lastMessage: string
  lastTime: string
  unreadCount: number
  isTop: number
}

export interface DashboardData {
  todayUsers: number
  todayPosts: number
  pendingSuggestions: number
  unreadMessages: number
  userTrend: number
  postTrend: number
  suggestionTrend: number
  messageTrend: number
  heatIndex: number
  hotPosts: Record<string, unknown>[]
  suggestionStatus: { name: string; value: number }[]
  userTrends: { date: string; users: number; posts: number }[]
  recentActivities: { operation: string; time: string; user: string }[]
}

export interface Role {
  id: number
  roleName: string
  roleCode: string
  description: string
  status: number
}

export interface ForumCategory {
  id: number
  categoryName: string
  description: string
  sort: number
  status: number
}

export interface SysSetting {
  id: number
  settingKey: string
  settingValue: string
  description: string
}

export interface SensitiveWord {
  id: number
  word: string
  status: number
}
