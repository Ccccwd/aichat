<template>
  <div class="chat-page">
    <aside class="history-panel">
      <div class="history-header">
        <div>
          <p class="panel-label">历史对话</p>
          <h3>全部房间</h3>
        </div>
        <a-button type="primary" size="small" ghost @click="createConversation">新对话</a-button>
      </div>
      <div class="history-list" v-if="histories.length">
        <div
          v-for="session in histories"
          :key="session.roomId"
          :class="['history-item', { active: session.roomId === activeRoomId }]"
          @click="selectConversation(session.roomId)"
        >
          <div class="history-title">{{ session.title }}</div>
          <div class="history-meta">
            <span>{{ formatTime(session.updatedAt || session.createdAt) }}</span>
            <span>房间 {{ session.roomId }}</span>
          </div>
          <p class="history-preview">{{ session.preview || '点击开始，AI 会给出题目' }}</p>
        </div>
      </div>
      <div v-else class="history-empty">
        <p>还没有对话</p>
        <a-button type="dashed" size="small" @click="createConversation">创建第一个对话</a-button>
      </div>
    </aside>

    <section class="conversation-panel">
      <header class="panel-header">
        <div>
          <p class="panel-label">AI 脑筋急转弯</p>
          <h2>房间号：{{ currentConversation?.roomId ?? '未选择' }}</h2>
        </div>
        <a-button type="default" @click="createConversation">新房间</a-button>
      </header>

      <div class="messages-area" ref="chatAreaRef">
        <template v-if="messages.length">
          <div v-for="(msg, index) in messages" :key="index" :class="['message', msg.role]">
            <div class="avatar">
              <a-avatar :style="{ backgroundColor: msg.role === 'ai' ? '#6d4cd9' : '#ff8a65' }">
                {{ msg.role === 'ai' ? 'AI' : '我' }}
              </a-avatar>
            </div>
            <div class="bubble">
              <p class="bubble-text">{{ msg.content }}</p>
              <span class="bubble-time">{{ formatTime(msg.timestamp) }}</span>
            </div>
          </div>
        </template>
        <div v-else class="messages-empty">
          <h3>选择或创建一个对话</h3>
          <p>点击「开始」后，AI 会立即给出题面并等待你的提问。</p>
        </div>
      </div>

      <div class="control-panel" v-if="currentConversation">
        <div class="game-actions">
          <a-button type="primary" :disabled="startDisabled" @click="handleStart">开始</a-button>
          <a-button danger :disabled="endDisabled" @click="handleEnd">结束</a-button>
        </div>
        <div class="chat-input">
          <a-input
            v-model:value="userInput"
            placeholder="请输入你的问题，例如：「他吃过别的肉吗？」"
            @pressEnter="sendMessage"
            :disabled="inputDisabled"
          />
          <a-button type="primary" :disabled="inputDisabled" @click="sendMessage">发送</a-button>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick, computed, watch } from 'vue';
import axios from 'axios';

const STORAGE_KEY = 'ai_brain_riddle_histories';
const histories = ref([]);
const activeRoomId = ref(null);
const userInput = ref('');
const chatAreaRef = ref(null);

const currentConversation = computed(() =>
  histories.value.find((item) => item.roomId === activeRoomId.value)
);

const messages = computed(() => currentConversation.value?.messages ?? []);

const startDisabled = computed(() => !currentConversation.value || currentConversation.value.started);
const endDisabled = computed(
  () => !currentConversation.value || !currentConversation.value.started || currentConversation.value.ended
);
const inputDisabled = computed(
  () => !currentConversation.value || !currentConversation.value.started || currentConversation.value.ended
);

const persistHistories = () => {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(histories.value));
};

const generateRoomId = () => Math.floor(Math.random() * 900000 + 100000);

const createConversation = () => {
  const roomId = generateRoomId();
  const conversation = {
    roomId,
    title: `对话 ${roomId}`,
    createdAt: Date.now(),
    updatedAt: Date.now(),
    preview: '',
    messages: [],
    started: false,
    ended: false
  };
  histories.value = [conversation, ...histories.value];
  activeRoomId.value = roomId;
  userInput.value = '';
  persistHistories();
};

const selectConversation = (roomId) => {
  activeRoomId.value = roomId;
  userInput.value = '';
};

const addMessage = (role, content) => {
  if (!currentConversation.value) return;
  currentConversation.value.messages.push({ role, content, timestamp: Date.now() });
  currentConversation.value.preview = content;
  currentConversation.value.updatedAt = Date.now();
  histories.value = [...histories.value];
  persistHistories();
};

const scrollToBottom = async () => {
  await nextTick();
  if (chatAreaRef.value) {
    chatAreaRef.value.scrollTop = chatAreaRef.value.scrollHeight;
  }
};

watch(
  messages,
  () => {
    scrollToBottom();
  },
  { deep: true }
);

const sendToBackend = async (prompt) => {
  if (!currentConversation.value) return '请先创建房间';
  try {
    const response = await axios.post(
      `http://localhost:8080/${currentConversation.value.roomId}/chat`,
      null,
      { params: { userPrompt: prompt } }
    );
    return response.data;
  } catch (error) {
    console.error('请求失败:', error);
    return '请求失败，请稍后重试';
  }
};

const handleStart = async () => {
  if (!currentConversation.value) {
    createConversation();
  }
  const conversation = currentConversation.value;
  if (!conversation || conversation.started) return;

  addMessage('user', '开始');
  const reply = await sendToBackend('开始');
  addMessage('ai', reply);
  conversation.started = true;
  conversation.ended = false;
  persistHistories();
  checkGameEnd(reply);
};

const sendMessage = async () => {
  if (!currentConversation.value || !currentConversation.value.started || currentConversation.value.ended) return;
  if (!userInput.value.trim()) return;

  const content = userInput.value.trim();
  userInput.value = '';

  addMessage('user', content);
  const reply = await sendToBackend(content);
  addMessage('ai', reply);
  checkGameEnd(reply);
};

const checkGameEnd = (reply) => {
  if (!currentConversation.value) return;
  if (reply.includes('游戏结束')) {
    currentConversation.value.ended = true;
    persistHistories();
  }
};

const handleEnd = async () => {
  if (!currentConversation.value || currentConversation.value.ended) return;
  addMessage('user', '退出');
  const reply = await sendToBackend('退出');
  addMessage('ai', reply);
  currentConversation.value.ended = true;
  persistHistories();
};

const formatTime = (timestamp) => {
  if (!timestamp) return '';
  const date = new Date(timestamp);
  return `${date.getHours().toString().padStart(2, '0')}:${date.getMinutes()
    .toString()
    .padStart(2, '0')}`;
};

onMounted(() => {
  const cache = localStorage.getItem(STORAGE_KEY);
  if (cache) {
    try {
      const parsed = JSON.parse(cache);
      histories.value = Array.isArray(parsed) ? parsed : [];
      activeRoomId.value = histories.value[0]?.roomId ?? null;
    } catch (e) {
      histories.value = [];
    }
  }
  if (!histories.value.length) {
    createConversation();
  }
});
</script>

<style scoped>
.chat-page {
  display: flex;
  min-height: 100vh;
  background: #f6f8fb;
  color: #1f2b6c;
}

.history-panel {
  width: 280px;
  background: linear-gradient(180deg, #5b68ff, #7c4dff);
  color: #fff;
  padding: 24px 20px;
  display: flex;
  flex-direction: column;
}

.history-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.history-header h3 {
  margin: 0;
}

.panel-label {
  font-size: 12px;
  letter-spacing: 1.2px;
  text-transform: uppercase;
  color: rgba(255, 255, 255, 0.7);
  margin: 0;
}

.history-list {
  flex: 1;
  overflow-y: auto;
  padding-right: 6px;
}

.history-item {
  background: rgba(255, 255, 255, 0.12);
  border-radius: 14px;
  padding: 16px;
  margin-bottom: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.history-item.active {
  background: rgba(255, 255, 255, 0.95);
  color: #4a3aff;
}

.history-title {
  font-weight: 600;
  margin-bottom: 8px;
}

.history-meta {
  font-size: 12px;
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  opacity: 0.9;
}

.history-preview {
  font-size: 13px;
  line-height: 1.4;
  opacity: 0.85;
}

.history-empty {
  text-align: center;
  margin-top: 40px;
}

.conversation-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 32px;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.messages-area {
  flex: 1;
  background: #fff;
  border-radius: 20px;
  padding: 24px;
  overflow-y: auto;
  box-shadow: 0 12px 40px rgba(31, 43, 108, 0.08);
}

.messages-empty {
  text-align: center;
  color: #7c89b1;
  margin-top: 80px;
}

.message {
  display: flex;
  gap: 12px;
  margin-bottom: 18px;
}

.message.user {
  flex-direction: row-reverse;
}

.bubble {
  max-width: 60%;
  padding: 14px 18px;
  border-radius: 18px;
  background: #f2f3ff;
  color: #4a4f78;
}

.message.user .bubble {
  background: #4ca1ff;
  color: #fff;
}

.bubble-text {
  margin: 0 0 6px 0;
  white-space: pre-wrap;
}

.bubble-time {
  font-size: 11px;
  opacity: 0.75;
}

.control-panel {
  margin-top: 20px;
  background: #fff;
  border-radius: 16px;
  padding: 20px;
  box-shadow: 0 8px 30px rgba(31, 43, 108, 0.05);
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.game-actions {
  display: flex;
  gap: 12px;
}

.chat-input {
  display: flex;
  gap: 12px;
}

.chat-input .ant-input {
  flex: 1;
}

@media (max-width: 1024px) {
  .chat-page {
    flex-direction: column;
  }

  .history-panel {
    width: 100%;
    border-bottom-left-radius: 40px;
    border-bottom-right-radius: 40px;
  }
}

@media (max-width: 640px) {
  .conversation-panel {
    padding: 20px;
  }

  .bubble {
    max-width: 80%;
  }

  .chat-input {
    flex-direction: column;
  }
}
</style>
