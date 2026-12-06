import request from '@/utils/request'
import type { Comment, Result } from '@/types'

export function getComments(postId: number) {
  return request.get<any, Result<Comment[]>>(`/posts/${postId}/comments`)
}

export function createComment(postId: number, data: { content: string; parentId?: number }) {
  return request.post<any, Result<void>>(`/posts/${postId}/comments`, data)
}

export function deleteComment(id: number) {
  return request.delete<any, Result<void>>(`/comments/${id}`)
}

export function getMyComments() {
  return request.get<any, Result<Comment[]>>('/comments/my')
}
