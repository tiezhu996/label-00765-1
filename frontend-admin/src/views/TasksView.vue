<template>
  <div class="tasks-view">
    <div class="card stats-card">
      <div class="card-title">
        <span>任务统计</span>
      </div>
      <div class="stats-grid">
        <div class="stat-item">
          <div class="stat-value stat-total">{{ stats.totalTasks || 0 }}</div>
          <div class="stat-label">总任务数</div>
        </div>
        <div class="stat-item">
          <div class="stat-value stat-pending">{{ stats.pendingCount || 0 }}</div>
          <div class="stat-label">
            <el-tag type="info" size="small">等待中</el-tag>
          </div>
        </div>
        <div class="stat-item">
          <div class="stat-value stat-running">{{ stats.runningCount || 0 }}</div>
          <div class="stat-label">
            <el-tag size="small">导入中</el-tag>
          </div>
        </div>
        <div class="stat-item">
          <div class="stat-value stat-completed">{{ stats.completedCount || 0 }}</div>
          <div class="stat-label">
            <el-tag type="success" size="small">已完成</el-tag>
          </div>
        </div>
        <div class="stat-item">
          <div class="stat-value stat-failed">{{ stats.failedCount || 0 }}</div>
          <div class="stat-label">
            <el-tag type="danger" size="small">失败</el-tag>
          </div>
        </div>
        <div class="stat-item">
          <div class="stat-value stat-cancelled">{{ stats.cancelledCount || 0 }}</div>
          <div class="stat-label">
            <el-tag type="warning" size="small">已取消</el-tag>
          </div>
        </div>
        <div class="stat-item stat-item--wide">
          <div class="stat-value stat-imported">{{ formatNumber(stats.totalImportedRows || 0) }}</div>
          <div class="stat-label">成功导入总行数</div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="card-title">
        <span>导入任务列表</span>
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 160px" @change="loadTasks">
          <el-option label="等待中" value="PENDING" />
          <el-option label="导入中" value="RUNNING" />
          <el-option label="已完成" value="COMPLETED" />
          <el-option label="失败" value="FAILED" />
          <el-option label="已取消" value="CANCELLED" />
        </el-select>
      </div>

      <el-table :data="tasks" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="fileName" label="文件名" min-width="180" show-overflow-tooltip />
        <el-table-column prop="targetTable" label="目标表" width="150" />
        <el-table-column prop="dbType" label="数据库" width="90">
          <template #default="{ row }">
            <el-tag size="small">{{ row.dbType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="进度" width="200">
          <template #default="{ row }">
            <el-progress
              :percentage="row.totalRows > 0 ? Math.round(row.importedRows / row.totalRows * 100) : 0"
              :status="row.status === 'COMPLETED' ? 'success' : row.status === 'FAILED' ? 'exception' : undefined"
              :stroke-width="6"
            />
            <div style="font-size: 12px; color: #909399; margin-top: 2px">
              {{ row.importedRows || 0 }} / {{ row.totalRows || 0 }}
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="speed" label="速度" width="100">
          <template #default="{ row }">{{ row.speed || 0 }} 行/秒</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'RUNNING'"
              type="danger"
              size="small"
              link
              @click="cancelTask(row.id)"
            >取消</el-button>
            <el-button
              v-if="row.status === 'FAILED'"
              type="warning"
              size="small"
              link
              @click="retryTask(row.id)"
            >重试</el-button>
            <el-button
              type="primary"
              size="small"
              link
              @click="viewLogs(row.id)"
            >日志</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top: 16px; display: flex; justify-content: flex-end">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @size-change="loadTasks"
          @current-change="loadTasks"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { importApi } from '@/api'

const router = useRouter()
const tasks = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(20)
const total = ref(0)
const statusFilter = ref('')
const stats = ref({
  totalTasks: 0,
  pendingCount: 0,
  runningCount: 0,
  completedCount: 0,
  failedCount: 0,
  cancelledCount: 0,
  totalImportedRows: 0,
})

async function loadStats() {
  try {
    const res = await importApi.getTaskStats()
    stats.value = res.data
  } catch (e) {
    // stats are non-critical, silently ignore
  }
}

async function loadTasks() {
  loading.value = true
  try {
    const res = await importApi.listTasks(page.value, pageSize.value, statusFilter.value || undefined)
    tasks.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
  loadStats()
}

async function cancelTask(id) {
  await importApi.cancel(id)
  ElMessage.info('取消请求已发送')
  setTimeout(loadTasks, 1000)
}

async function retryTask(id) {
  await importApi.retry(id)
  ElMessage.success('重试已启动')
  setTimeout(loadTasks, 1000)
}

function viewLogs(taskId) {
  router.push({ path: '/logs', query: { taskId } })
}

function statusType(s) {
  return { PENDING: 'info', RUNNING: '', COMPLETED: 'success', FAILED: 'danger', CANCELLED: 'warning' }[s] || 'info'
}

function statusLabel(s) {
  return { PENDING: '等待中', RUNNING: '导入中', COMPLETED: '已完成', FAILED: '失败', CANCELLED: '已取消' }[s] || s
}

function formatNumber(num) {
  if (num >= 10000) {
    return (num / 10000).toFixed(1).replace(/\.0$/, '') + '万'
  }
  return num.toLocaleString()
}

onMounted(loadTasks)
</script>

<style lang="scss" scoped>
.tasks-view {
  .card-title {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
}

.stats-card {
  .stats-grid {
    display: grid;
    grid-template-columns: repeat(7, 1fr);
    gap: 16px;
  }

  .stat-item {
    text-align: center;
    padding: 16px 8px;
    border-radius: 8px;
    background: #F5F7FA;
    transition: transform 0.2s ease, box-shadow 0.2s ease;

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
    }

    &--wide {
      grid-column: span 1;
    }
  }

  .stat-value {
    font-size: 28px;
    font-weight: 700;
    line-height: 1.2;
    margin-bottom: 8px;
  }

  .stat-label {
    font-size: 13px;
    color: #606266;
    display: flex;
    justify-content: center;
  }

  .stat-total { color: #303133; }
  .stat-pending { color: #909399; }
  .stat-running { color: #409EFF; }
  .stat-completed { color: #67C23A; }
  .stat-failed { color: #F56C6C; }
  .stat-cancelled { color: #E6A23C; }
  .stat-imported { color: #67C23A; }
}

@media screen and (max-width: 1024px) {
  .stats-card .stats-grid {
    grid-template-columns: repeat(4, 1fr);
  }
}

@media screen and (max-width: 768px) {
  .stats-card .stats-grid {
    grid-template-columns: repeat(3, 1fr);
    gap: 8px;
  }
  .stats-card .stat-item {
    padding: 12px 4px;
  }
  .stats-card .stat-value {
    font-size: 22px;
  }
}

@media screen and (max-width: 480px) {
  .stats-card .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
