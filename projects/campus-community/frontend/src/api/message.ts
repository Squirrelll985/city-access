import request from '@/utils/request'
import type { Conversation, Message, Result } from '@/types'

export function getConversations() {
  return request.get<any, Result<Conversation[]>>('/messages/conversations')
}

export function getConversation(userId: number) {
  return request.get<any, Result<Message[]>>(`/messages/conversations/${userId}`)
}

export function sendMessage(data: { receiverId: number; content: string }) {
  return request.post<any, Result<void>>('/messages', data)
}

export function markRead(id: number) {
  return request.put<any, Result<void>>(`/messages/${id}/read`)
}

export function deleteMessage(id: number) {
  return request.delete<any, Result<void>>(`/messages/${id}`)
}

export function getUnreadCount() {
  return request.get<any, Result<number>>('/messages/unread-count')
}
