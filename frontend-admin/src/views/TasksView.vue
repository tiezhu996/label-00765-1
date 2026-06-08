<template>
  <div class="tasks-view">
    <div v-if="stats" class="card stats-panel">
      <div class="card-title">
        <span>任务统计</span>
      </div>
      <div class="stats-row">
        <div class="stat-card">
          <div class="stat-num">{{ stats.total || 0 }}</div>
          <div class="stat-label">任务总数</div>
        </div>
        <div class="stat-card pending">
          <div class="stat-num">{{ statusCount('PENDING') }}</div>
          <div class="stat-label">等待中</div>
        </div>
        <div class="stat-card running">
          <div class="stat-num">{{ statusCount('RUNNING') }}</div>
          <div class="stat-label">导入中</div>
        </div>
        <div class="stat-card completed">
          <div class="stat-num">{{ statusCount('COMPLETED') }}</div>
          <div class="stat-label">已完成</div>
        </div>
        <div class="stat-card failed">
          <div class="stat-num">{{ statusCount('FAILED') }}</div>
          <div class="stat-label">失败</div>
        </div>
        <div class="stat-card cancelled">
          <div class="stat-num">{{ statusCount('CANCELLED') }}</div>
          <div class="stat-label">已取消</div>
        </div>
        <div class="stat-card imported">
          <div class="stat-num">{{ stats.importedRowsTotal || 0 }}</div>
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
const stats = ref(null)

async function loadTasks() {
  loading.value = true
  try {
    const res = await importApi.listTasks(page.value, pageSize.value, statusFilter.value || undefined)
    tasks.value = res.data.records
    total.value = res.data.total
    await loadStats()
  } finally {
    loading.value = false
  }
}

async function loadStats() {
  try {
    const res = await importApi.taskStats()
    stats.value = res.data
  } catch (e) {
    // 统计失败不影响列表展示
  }
}

function statusCount(key) {
  return stats.value?.statusCounts?.[key] || 0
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

onMounted(loadTasks)
</script>

<style lang="scss" scoped>
.tasks-view {
  .card-title {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .stats-row {
    display: grid;
    grid-template-columns: repeat(7, 1fr);
    gap: 16px;

    .stat-card {
      text-align: center;
      padding: 16px;
      border-radius: 8px;
      background: #f5f7fa;

      .stat-num {
        font-size: 24px;
        font-weight: 700;
        color: #303133;
      }
      .stat-label {
        font-size: 12px;
        color: #909399;
        margin-top: 4px;
      }

      &.pending { background: #f4f4f5; .stat-num { color: #909399; } }
      &.running { background: #ecf5ff; .stat-num { color: #409eff; } }
      &.completed { background: #f0f9eb; .stat-num { color: #67c23a; } }
      &.failed { background: #fef0f0; .stat-num { color: #f56c6c; } }
      &.cancelled { background: #fdf6ec; .stat-num { color: #e6a23c; } }
      &.imported { background: #f0f9eb; .stat-num { color: #67c23a; } }
    }
  }
}

@media screen and (max-width: 1024px) {
  .tasks-view .stats-row {
    grid-template-columns: repeat(4, 1fr);
  }
}

@media screen and (max-width: 768px) {
  .tasks-view .stats-row {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
