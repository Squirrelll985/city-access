package com.campus.community.service;

import com.campus.community.dto.MessageDTO;
import com.campus.community.vo.ConversationVO;
import com.campus.community.vo.MessageVO;

import java.util.List;

public interface MessageService {
    List<ConversationVO> conversations();
    List<MessageVO> getConversation(Long userId);
    void send(MessageDTO dto);
    void markRead(Long id);
    void delete(Long id);
    Long unreadCount();
}
