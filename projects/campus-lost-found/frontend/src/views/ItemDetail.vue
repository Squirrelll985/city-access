<template>
  <div class="page" v-loading="loading">
    <div class="card-box" v-if="item">
      <el-page-header content="信息详情" @back="$router.back()"/>

      <div class="detail">
        <div class="left">
          <img v-if="item.image" :src="item.image" class="big-img" alt="物品图片"/>
          <div v-else class="big-img big-img-empty">暂无图片</div>
        </div>
        <div class="right">
          <h2 class="item-title">
            {{ item.title }}
            <el-tag :type="item.status === '已认领' ? 'success' : 'warning'" size="small">
              {{ item.status }}
            </el-tag>
          </h2>
          <p><span class="label">信息类型：</span>{{ type === 'lost' ? '失物信息' : '招领信息' }}</p>
          <p><span class="label">物品类别：</span>{{ item.category || '未填写' }}</p>
          <p>
            <span class="label">{{ type === 'lost' ? '丢失地点：' : '拾获地点：' }}</span>
            {{ type === 'lost' ? item.lostLocation : item.foundLocation || '未填写' }}
          </p>
          <p>
            <span class="label">{{ type === 'lost' ? '丢失时间：' : '拾获时间：' }}</span>
            {{ type === 'lost' ? item.lostDate : item.foundDate || '未填写' }}
          </p>
          <p><span class="label">发布时间：</span>{{ item.createTime }}</p>
          <p v-if="publisher">
            <span class="label">发布人：</span>
            {{ publisher.realName || publisher.username }}
            <span class="muted" v-if="publisher.phone">（{{ publisher.phone }}）</span>
          </p>

          <div class="actions">
            <el-button v-if="canClaim" type="primary" icon="el-icon-s-claim" @click="claimVisible = true">
              申请认领
            </el-button>
            <el-button v-else-if="isOwner" type="info" plain disabled>这是我发布的信息</el-button>
            <el-button v-else plain disabled>该信息已认领</el-button>
          </div>
        </div>
      </div>

      <el-divider/>
      <h3 class="section-title">物品描述</h3>
      <p class="item-desc">{{ item.description || '暂无描述' }}</p>
    </div>

    <div class="card-box" v-if="item">
      <h3 class="section-title">留言评论（{{ messages.length }}）</h3>
      <div class="message-list">
        <div v-for="m in messages" :key="m.messageId" class="message-item" :class="{ reply: m.parentId > 0 }">
          <div class="message-head">
            <span class="name">{{ m.userName }}</span>
            <span class="muted">{{ m.createTime }}</span>
            <el-button v-if="m.userId === currentUserId || isAdmin" type="text" size="mini"
                       class="del-btn" @click="removeMessage(m)">删除</el-button>
          </div>
          <div class="message-content">{{ m.content }}</div>
          <el-button type="text" size="mini" @click="replyTo(m)">回复</el-button>
        </div>
        <div v-if="!messages.length" class="muted">还没有留言，来说两句吧~</div>
      </div>

      <el-input v-model="newContent" type="textarea" :rows="3" maxlength="500" show-word-limit
                :placeholder="replyTarget ? '回复 ' + replyTarget.userName + '：' : '请输入留言内容'"/>
      <div class="send-bar">
        <el-button v-if="replyTarget" size="mini" @click="replyTarget = null">取消回复</el-button>
        <el-button type="primary" :loading="sending" @click="sendMessage">发表留言</el-button>
      </div>
    </div>

    <el-dialog title="申请认领" :visible.sync="claimVisible" width="480px">
      <el-form :model="claimForm" label-width="90px">
        <el-form-item label="认领物品">
          <span>{{ item && item.title }}</span>
        </el-form-item>
        <el-form-item label="认领说明">
          <el-input v-model="claimForm.claimDesc" type="textarea" :rows="4" maxlength="500"
                    show-word-limit placeholder="请描述物品特征、丢失时间等，方便发布者核实"/>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="claimVisible = false">取 消</el-button>
        <el-button type="primary" :loading="claiming" @click="submitClaim">提交申请</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { getLost, getFound, listMessages, addMessage, deleteMessage, applyClaim } from '../api'

export default {
  name: 'ItemDetail',
  data() {
    return {
      loading: false,
      item: null,
      publisher: null,
      messages: [],
      newContent: '',
      replyTarget: null,
      sending: false,
      claimVisible: false,
      claiming: false,
      claimForm: { claimDesc: '' }
    }
  },
  computed: {
    type() {
      return this.$route.params.type
    },
    id() {
      return this.$route.params.id
    },
    currentUserId() {
      const user = JSON.parse(localStorage.getItem('user') || '{}')
      return user.userId
    },
    isAdmin() {
      const user = JSON.parse(localStorage.getItem('user') || '{}')
      return user.role === 'ADMIN'
    },
    isOwner() {
      return this.item && this.item.userId === this.currentUserId
    },
    canClaim() {
      return this.item && this.item.status === '待认领' && !this.isOwner
    }
  },
  mounted() {
    this.fetchDetail()
    this.fetchMessages()
  },
  methods: {
    fetchDetail() {
      this.loading = true
      const request = this.type === 'lost' ? getLost(this.id) : getFound(this.id)
      request.then(res => {
        this.item = res.data.item
        this.publisher = res.data.publisher
      }).finally(() => {
        this.loading = false
      })
    },
    fetchMessages() {
      listMessages({ itemType: this.type, itemId: this.id }).then(res => {
        this.messages = res.data || []
      })
    },
    sendMessage() {
      if (!this.newContent.trim()) {
        this.$message.warning('请输入留言内容')
        return
      }
      this.sending = true
      addMessage({
        itemType: this.type,
        itemId: Number(this.id),
        content: this.newContent.trim(),
        parentId: this.replyTarget ? this.replyTarget.messageId : 0
      }).then(() => {
        this.$message.success('留言成功')
        this.newContent = ''
        this.replyTarget = null
        this.fetchMessages()
      }).finally(() => {
        this.sending = false
      })
    },
    replyTo(message) {
      this.replyTarget = message
    },
    removeMessage(message) {
      this.$confirm('确定删除这条留言吗？', '提示', { type: 'warning' }).then(() => {
        deleteMessage(message.messageId).then(() => {
          this.$message.success('删除成功')
          this.fetchMessages()
        })
      }).catch(() => {})
    },
    submitClaim() {
      if (!this.claimForm.claimDesc.trim()) {
        this.$message.warning('请填写认领说明')
        return
      }
      const data = { claimDesc: this.claimForm.claimDesc.trim() }
      if (this.type === 'lost') {
        data.lostItemId = Number(this.id)
      } else {
        data.foundItemId = Number(this.id)
      }
      this.claiming = true
      applyClaim(data).then(() => {
        this.$message.success('认领申请已提交，请等待审核')
        this.claimVisible = false
        this.claimForm.claimDesc = ''
      }).finally(() => {
        this.claiming = false
      })
    }
  }
}
</script>

<style scoped>
.detail {
  display: flex;
  gap: 28px;
  margin-top: 16px;
}

.left {
  flex: 0 0 300px;
}

.big-img {
  width: 300px;
  height: 225px;
  object-fit: cover;
  border-radius: 6px;
  background: #f0f2f5;
}

.big-img-empty {
  line-height: 225px;
  text-align: center;
  color: #c0c4cc;
}

.right {
  flex: 1;
}

.item-title {
  margin: 0 0 16px;
  font-size: 20px;
}

.label {
  color: #909399;
}

.actions {
  margin-top: 18px;
}

.section-title {
  font-size: 16px;
  margin: 6px 0 12px;
}

.message-list {
  max-height: 320px;
  overflow-y: auto;
  margin-bottom: 14px;
}

.message-item {
  padding: 8px 10px;
  border-bottom: 1px dashed #ebeef5;
}

.message-item.reply {
  margin-left: 24px;
  background: #fafafa;
}

.message-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 4px;
}

.message-head .name {
  font-weight: 600;
}

.del-btn {
  margin-left: auto;
}

.message-content {
  line-height: 1.6;
}

.send-bar {
  margin-top: 10px;
  text-align: right;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
