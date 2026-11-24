<template>
  <div class="page-container">
    <div class="page-title">开始面试</div>

    <el-row :gutter="16">
      <el-col :span="8" v-for="item in directionList" :key="item.id">
        <el-card shadow="hover" class="direction-card">
          <div class="dir-name">{{ item.name }}</div>
          <p class="dir-desc">{{ item.description }}</p>
          <div class="dir-meta">
            <el-tag effect="plain">默认 {{ item.roundCount }} 轮</el-tag>
          </div>
          <el-button type="primary" class="start-btn" @click="startInterview(item)">
            进入面试
          </el-button>
        </el-card>
      </el-col>
    </el-row>

    <!-- 面试答题弹窗 -->
    <el-dialog v-model="interviewVisible" title="模拟面试" width="720px" :close-on-click-modal="false">
      <div class="session-info">
        <span>当前岗位：{{ currentDirection.name }}</span>
        <el-divider direction="vertical" />
        <span>第 {{ currentSeq }} / {{ questionList.length }} 题</span>
      </div>

      <el-card v-if="currentQuestion" shadow="never" class="question-card">
        <template #header>
          <el-tag size="small">{{ currentQuestion.category }}</el-tag>
          <el-tag :type="['', 'success', 'warning', 'danger'][currentQuestion.difficulty]" size="small" style="margin-left: 8px">
            难度 {{ ['', '易', '中', '难'][currentQuestion.difficulty] }}
          </el-tag>
        </template>
        <p class="question-content">{{ currentQuestion.content }}</p>
        <el-input
          v-model="answerText"
          type="textarea"
          :rows="6"
          placeholder="请输入你的作答内容..."
        />
      </el-card>

      <template #footer>
        <el-button @click="interviewVisible = false">退出面试</el-button>
        <el-button type="primary" @click="nextQuestion">
          {{ currentSeq === questionList.length ? '提交评测' : '下一题' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const router = useRouter()
const directionList = ref([])
const interviewVisible = ref(false)
const currentDirection = ref({})
const questionList = ref([])
const currentSeq = ref(1)
const answerText = ref('')
const answerMap = reactive({})

const currentQuestion = ref(null)

const loadDirection = async () => {
  const res = await request.get('/direction/list')
  directionList.value = res || [
    { id: 1, name: 'Java 后端开发', description: '面向初级 Java 后端岗位，考察基础、框架与工程能力', roundCount: 2 },
    { id: 2, name: '前端开发', description: '面向初级前端岗位，考察基础、框架与性能优化', roundCount: 2 },
    { id: 3, name: '软件测试', description: '面向初级测试岗位，考察用例设计、缺陷管理与自动化', roundCount: 2 }
  ]
}

const startInterview = async (dir) => {
  currentDirection.value = dir
  const res = await request.get('/question/list', { params: { directionId: dir.id } })
  questionList.value = res || []
  currentSeq.value = 1
  answerMap.value = {}
  currentQuestion.value = questionList.value[0]
  interviewVisible.value = true
}

const nextQuestion = () => {
  answerMap.value[currentQuestion.value.id] = answerText.value
  if (currentSeq.value === questionList.value.length) {
    submitInterview()
  } else {
    currentSeq.value += 1
    currentQuestion.value = questionList.value[currentSeq.value - 1]
    answerText.value = answerMap.value[currentQuestion.value.id] || ''
  }
}

const submitInterview = async () => {
  const payload = {
    directionId: currentDirection.value.id,
    answers: Object.entries(answerMap.value).map(([qid, text]) => ({ questionId: qid, answerText: text }))
  }
  await request.post('/interview/submit', payload)
  ElMessage.success('提交成功，正在生成评测报告')
  interviewVisible.value = false
  router.push('/history')
}

onMounted(loadDirection)
</script>

<style scoped>
.direction-card {
  min-height: 220px;
  border-radius: 12px;
}

.dir-name {
  font-size: 17px;
  font-weight: 600;
  color: #1e293b;
  margin-bottom: 10px;
}

.dir-desc {
  color: #64748b;
  font-size: 14px;
  min-height: 60px;
}

.dir-meta {
  margin-bottom: 16px;
}

.start-btn {
  width: 100%;
  background: var(--primary-orange);
  border-color: var(--primary-orange);
}

.session-info {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
  color: var(--cold-text);
}

.question-card {
  margin-top: 8px;
}

.question-content {
  font-size: 15px;
  color: #1e293b;
  margin-bottom: 16px;
  line-height: 1.7;
}
</style>
