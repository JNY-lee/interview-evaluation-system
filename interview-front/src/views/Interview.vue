<template>
<div class="interview-page">
  <h2>模拟面试</h2>
  <el-select v-model="selectedDirection" placeholder="选择岗位方向" :disabled="!!sessionId">
    <el-option v-for="d in dirList" :key="d.id" :label="d.name" :value="d.id" />
  </el-select>
  <el-select v-model="selectedRound" placeholder="选择轮次" style="width:130px;margin-left:10px" :disabled="!!sessionId">
    <el-option label="第 1 轮" :value="1" />
    <el-option label="第 2 轮" :value="2" />
  </el-select>
  <el-button
    type="primary"
    style="margin-left:10px"
    @click="startInterview"
    :disabled="!selectedDirection || !!sessionId"
  >开始面试</el-button>

  <div v-if="curQuestion" class="q-block">
    <div class="round-hint">当前为第 {{ selectedRound }} 轮面试</div>
    <div class="progress-line">
      <el-progress :percentage="progressPercent" :stroke-width="10" style="flex:1" />
      <span class="remain">剩余 {{ remainCount }} 题</span>
    </div>

    <h3>题目{{ curQuestion.sequenceNo }}：{{ curQuestion.content }}</h3>

    <div v-if="followUp" class="follow-block">
      <el-alert :title="'追问：' + (followUp.content || '')" type="warning" :closable="false" />
    </div>

    <el-input v-model="answerText" type="textarea" rows="6" placeholder="在此输入你的回答" :disabled="!!followUp" />

    <div class="word-count">{{ answerText.length }} 字</div>

    <el-button v-if="!followUp" style="margin-top:10px" type="primary" :loading="submitting" :disabled="generating" @click="submitAnswer">
      提交答案
    </el-button>
    <el-button v-else style="margin-top:10px" type="primary" :loading="submitting" :disabled="generating" @click="continueNext">
      继续下一题
    </el-button>
    <el-button style="margin-top:10px;margin-left:10px" :disabled="generating" @click="handleFinishClick">
      结束面试
    </el-button>
    <span v-if="generating" class="generating">正在生成评测报告…</span>
  </div>
</div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const router = useRouter()

const dirList = ref([])
const selectedDirection = ref(null)
const selectedRound = ref(1)
const sessionId = ref(null)
const totalQuestions = ref(0)
const curQuestion = ref(null)
const answerText = ref('')
const followUp = ref(null)
const submitting = ref(false)
const generating = ref(false)

let questionStartTime = 0

// 进度 / 剩余题数：totalQuestions 来自 api.md #11 的 start 返回
const progressPercent = computed(() => {
  if (!totalQuestions.value) return 0
  const seq = curQuestion.value?.sequenceNo || 0
  return Math.min(100, Math.round((seq / totalQuestions.value) * 100))
})
const remainCount = computed(() =>
  Math.max(0, totalQuestions.value - (curQuestion.value?.sequenceNo || 0))
)

const loadDir = async () => {
  try {
    const res = await request.get('/directions')
    dirList.value = res.data || []
  } catch (e) { /* 拦截器已提示 */ }
}

// api.md #11 POST /interviews/start
const startInterview = async () => {
  try {
    const res = await request.post('/interviews/start', {
      directionId: selectedDirection.value,
      roundNo: selectedRound.value
    })
    sessionId.value = res.data.sessionId
    totalQuestions.value = res.data.totalQuestions || 0
    curQuestion.value = res.data.firstQuestion
    answerText.value = ''
    followUp.value = null
    questionStartTime = Date.now()
  } catch (e) { /* 拦截器已提示 */ }
}

// api.md #13 answer + #12 next
const submitAnswer = async () => {
  if (!answerText.value.trim() || submitting.value) return
  submitting.value = true
  try {
    const answerSeconds = Math.max(1, Math.round((Date.now() - questionStartTime) / 1000))

    const resAnswer = await request.post(`/interviews/${sessionId.value}/answer`, {
      questionId: curQuestion.value.id,
      sequenceNo: curQuestion.value.sequenceNo,
      answerText: answerText.value,
      answerSeconds
    })
    followUp.value = resAnswer.data?.followUp || null

    // 命中追问：先停留在当前题，让用户看到追问，点「继续下一题」后再取下一题
    if (followUp.value) return

    await goNext()
  } catch (e) { /* 拦截器已提示 */ } finally {
    submitting.value = false
  }
}

// 取下一题；没有下一题就结束面试
const goNext = async () => {
  const resNext = await request.get(`/interviews/${sessionId.value}/next`, {
    params: { currentSeq: curQuestion.value.sequenceNo }
  })

  if (resNext.data?.isLast) {
    // 最后一题答完自动结束，不再二次确认
    await finishInterview()
  } else {
    curQuestion.value = resNext.data.question
    answerText.value = ''
    questionStartTime = Date.now()
    followUp.value = null   // 清空上一题的追问，避免串到下一题
  }
}

// 看完追问后手动进入下一题
const continueNext = async () => {
  if (submitting.value) return
  submitting.value = true
  try {
    await goNext()
  } catch (e) { /* 拦截器已提示 */ } finally {
    submitting.value = false
  }
}

// 手动点"结束面试"：二次确认
const handleFinishClick = async () => {
  try {
    await ElMessageBox.confirm('确定结束本次面试吗？结束后将生成评测报告。', '提示', {
      type: 'warning'
    })
  } catch (e) {
    return // 点取消，不结束
  }
  await finishInterview()
}

// api.md #14 POST /interviews/{sid}/finish
const finishInterview = async () => {
  generating.value = true
  let tip = null
  try {
    tip = ElMessage({ message: '正在生成评测报告…', type: 'info', duration: 0 })

    const res = await request.post(`/interviews/${sessionId.value}/finish`, { abort: false })

    // finish 返回 { sessionId, status, totalScore, reportId }。
    // 报告接口是按 sessionId 查询的（/interviews/{sessionId}/report），所以用 sessionId 跳转。
    const sid = res.data?.sessionId || sessionId.value

    if (tip) tip.close()
    router.push({ name: 'Report', params: { sessionId: sid } })
  } catch (e) {
    if (tip) tip.close()
    // 拦截器已提示
  } finally {
    generating.value = false
  }
}

onMounted(loadDir)
</script>

<style scoped>
.interview-page { padding: 20px; }
.q-block { margin-top: 20px; padding: 20px; background: #fff; border-radius: 8px; }
.round-hint { margin-bottom: 12px; color: #64748b; font-size: 14px; }
.progress-line { display: flex; align-items: center; gap: 16px; margin-bottom: 16px; }
.remain { white-space: nowrap; color: #64748b; font-size: 14px; }
.follow-block { margin: 12px 0; }
.word-count { margin-top: 6px; text-align: right; color: #94a3b8; font-size: 12px; }
.generating { margin-left: 12px; color: #f97316; font-size: 13px; }
h3 { font-size: 16px; color: #1e293b; }
</style>