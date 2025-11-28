package com.cwd.aichat.service;

import com.cwd.aichat.model.ChatRoom;

import java.util.List;

public interface ChatService {
    //实现用户与ai聊天；
    String doChat(long roomId, String userPrompt);
    //返回对话列表；
    List<ChatRoom> getChatRoomList();
}
