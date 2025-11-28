<template>
  <div class="home">
    <div class="hero-card">
      <p class="tag">AI Brain Riddle</p>
      <h1>AI 脑筋急转弯</h1>
      <p class="description">
        点击开始，与 AI 主持人一起玩“是 / 否 / 无关”的推理游戏，体验刺激的海龟汤挑战，并随时回顾你的推理历程。
      </p>
      <a-button type="primary" size="large" @click="startGame">开始游戏</a-button>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router';

const router = useRouter();

const startGame = () => {
  router.push('/chat');
};
</script>

<style scoped>
.home {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: radial-gradient(circle at top, #b1c5ff 0%, #d7e5ff 40%, #f4f6fb 100%);
  padding: 40px 16px;
}

.hero-card {
  max-width: 540px;
  width: 100%;
  background: #ffffffdd;
  border-radius: 32px;
  padding: 48px 56px;
  box-shadow: 0 20px 60px rgba(86, 113, 229, 0.25);
  text-align: left;
}

.tag {
  display: inline-block;
  padding: 6px 16px;
  border-radius: 999px;
  background: rgba(109, 76, 217, 0.1);
  color: #6d4cd9;
  font-weight: 600;
  margin-bottom: 24px;
}

h1 {
  font-size: 48px;
  line-height: 1.1;
  color: #1f2b6c;
  margin-bottom: 16px;
}

.description {
  font-size: 17px;
  line-height: 1.8;
  color: #4b577a;
  margin-bottom: 32px;
}

.ant-btn {
  width: 180px;
  height: 48px;
  font-size: 18px;
  border-radius: 999px;
  background: linear-gradient(120deg, #6d4cd9, #4ca1ff);
  border: none;
}

.ant-btn:hover {
  opacity: 0.9;
}

@media (max-width: 640px) {
  .hero-card {
    padding: 32px;
    text-align: center;
  }

  h1 {
    font-size: 38px;
  }
}
</style>
