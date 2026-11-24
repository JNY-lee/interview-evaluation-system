<template>
  <div class="page-container">
    <div class="page-title">评测报告 #{{ sessionId }}</div>

    <el-row :gutter="16">
      <el-col :span="8">
        <el-card shadow="never" class="score-card">
          <div class="score-label">最终总分</div>
          <div class="score-value">{{ report.totalScore || '--' }}</div>
          <el-tag :type="report.totalScore >= 80 ? 'success' : report.totalScore >= 60 ? 'warning' : 'danger'" effect="dark">
            {{ report.totalScore >= 80 ? '优秀' : report.totalScore >= 60 ? '合格' : '待提升' }}
          </el-tag>
        </el-card>
      </el-col>
      <el-col :span="16">
        <el-card shadow="never">
          <template #header>总体评价</template>
          <p class="summary-text">{{ report.summary || '暂无评价' }}</p>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" style="margin-top: 20px">
      <template #header>能力维度得分</template>
      <el-table :data="itemList" border>
        <el-table-column prop="dimension" label="能力维度" width="140" />
        <el-table-column prop="score" label="得分（满分20）" width="140" />
        <el-table-column prop="reason" label="评分理由" />
      </el-table>
    </el-card>

    <el-card shadow="never" style="margin-top: 20px">
      <template #header>改进建议</template>
      <ul class="suggest-list">
        <li v-for="(line, idx) in suggestionList" :key="idx">{{ line }}</li>
      </ul>
    </el-card>

    <el-card shadow="never" style="margin-top: 20px">
      <template #header>作答回顾</template>
      <div v-for="(ans, idx) in answerList" :key="ans.id" class="answer-block">
        <div class="answer-q">第{{ idx + 1 }}题：{{ ans.content }}</div>
        <div class="answer-a">你的回答：{{ ans.answerText }}</div>
      </div>
    </el-card>

    <el-button style="margin-top: 20px" @click="$router.back()">返回上一页</el-button>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import request from '@/utils/request'

const route = useRoute()
const sessionId = route.params.sessionId

const report = ref({})
const itemList = ref([])
const answerList = ref([])

const suggestionList = computed(() => {
  if (!report.value.suggestions) return []
  return report.value.suggestions.split(/\n|;/).filter(Boolean)
})

const loadReport = async () => {
  const res = await request.get(`/report/detail/${sessionId}`)
  if (res) {
    report.value = res.evaluation || {}
    itemList.value = res.items || []
    answerList.value = res.answers || []
  } else {
    // 种子数据兜底展示
    report.value = sessionId == 1
      ? { totalScore: 76.50, summary: '基础概念掌握尚可，表达偏简略，缺少原理与场景说明。', suggestions: '回答时补上时间复杂度与适用场景；先给结论再展开原因；结合项目举例。' }
      : { totalScore: 82.00, summary: '概念准确、能说出设计原因，逻辑清晰，举例偏少。', suggestions: '继续加强场景题练习；回答控制在 1 分钟内讲完重点；补充异常与边界情况。' }
    itemList.value = sessionId == 1 ? [
      { dimension: '专业知识', score: 16.00, reason: '能说出基本概念，但 HashMap 原理表述不完整' },
      { dimension: '逻辑思维', score: 14.50, reason: '回答缺少层次，未先给结论' },
      { dimension: '语言表达', score: 13.00, reason: '句子过短，术语使用不规范' },
      { dimension: '岗位匹配', score: 16.00, reason: '方向正确，深度不足' },
      { dimension: '应变能力', score: 17.00, reason: '追问后能补充说明' }
    ] : [
      { dimension: '专业知识', score: 17.50, reason: '概念准确，能说明 2 的幂原因' },
      { dimension: '逻辑思维', score: 16.50, reason: '先结论后原因，结构清晰' },
      { dimension: '语言表达', score: 15.00, reason: '表达流畅，举例偏少' },
      { dimension: '岗位匹配', score: 16.50, reason: '符合初级后端要求' },
      { dimension: '应变能力', score: 16.50, reason: '能应对追问' }
    ]
  }
}

onMounted(loadReport)
</script>

<style scoped>
.score-card {
  text-align: center;
  padding: 20px 0;
}

.score-label {
  color: #64748b;
  font-size: 14px;
}

.score-value {
  font-size: 48px;
  font-weight: 700;
  color: var(--primary-orange);
  margin: 12px 0;
}

.summary-text {
  line-height: 1.8;
  color: var(--cold-text);
}

.suggest-list {
  padding-left: 20px;
  line-height: 2;
  color: var(--cold-text);
}

.answer-block {
  padding: 12px 0;
  border-bottom: 1px solid var(--border-cold);
}

.answer-q {
  font-weight: 600;
  color: #1e293b;
  margin-bottom: 6px;
}

.answer-a {
  color: #64748b;
  line-height: 1.7;
}
</style>
