<template>
  <div class="page">
    <div class="card-box">
      <el-page-header :content="isLost ? '发布失物信息' : '发布招领信息'" @back="$router.back()"/>

      <el-form ref="form" :model="form" :rules="rules" label-width="100px" class="form">
        <el-form-item label="物品标题" prop="title">
          <el-input v-model="form.title" maxlength="100" placeholder="例如：丢失一张校园卡"/>
        </el-form-item>
        <el-form-item label="物品类别" prop="category">
          <el-select v-model="form.category" placeholder="请选择类别" style="width: 220px">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c"/>
          </el-select>
        </el-form-item>
        <el-form-item :label="isLost ? '丢失地点' : '拾获地点'" prop="location">
          <el-input v-model="form.location" maxlength="100" placeholder="例如：第一食堂二楼"/>
        </el-form-item>
        <el-form-item :label="isLost ? '丢失时间' : '拾获时间'" prop="date">
          <el-date-picker v-model="form.date" type="date" value-format="yyyy-MM-dd"
                          placeholder="请选择日期" style="width: 220px"/>
        </el-form-item>
        <el-form-item label="物品描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="4" maxlength="500"
                    show-word-limit placeholder="请描述物品的颜色、特征、特殊标记等"/>
        </el-form-item>
        <el-form-item label="物品图片">
          <el-upload class="uploader" action="/api/upload" :headers="uploadHeaders"
                     :show-file-list="false" :before-upload="beforeUpload" :on-success="handleUploadSuccess">
            <img v-if="form.image" :src="form.image" class="preview" alt="物品图片"/>
            <div v-else class="uploader-empty">
              <i class="el-icon-plus"></i>
              <p>点击上传图片</p>
            </div>
          </el-upload>
          <div class="muted">支持 jpg/png，大小不超过 5MB，可不上传</div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="submit">发 布</el-button>
          <el-button @click="$router.back()">取 消</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script>
import { addLost, addFound } from '../api'

export default {
  name: 'Publish',
  data() {
    return {
      submitting: false,
      categories: ['证件类', '电子产品', '生活用品', '学习用品', '衣物', '其他'],
      form: {
        title: '',
        category: '',
        location: '',
        date: '',
        description: '',
        image: ''
      },
      rules: {
        title: [{ required: true, message: '请输入物品标题', trigger: 'blur' }],
        category: [{ required: true, message: '请选择物品类别', trigger: 'change' }],
        location: [{ required: true, message: '请输入地点', trigger: 'blur' }],
        date: [{ required: true, message: '请选择时间', trigger: 'change' }]
      }
    }
  },
  computed: {
    isLost() {
      return (this.$route.query.type || 'lost') === 'lost'
    },
    uploadHeaders() {
      return { token: localStorage.getItem('token') || '' }
    }
  },
  watch: {
    '$route.query.type'() {
      this.resetForm()
    }
  },
  methods: {
    resetForm() {
      this.$refs.form && this.$refs.form.resetFields()
      this.form = { title: '', category: '', location: '', date: '', description: '', image: '' }
    },
    beforeUpload(file) {
      const isImage = ['image/jpeg', 'image/png', 'image/gif', 'image/bmp'].includes(file.type)
      if (!isImage) {
        this.$message.error('只能上传图片文件')
        return false
      }
      if (file.size > 5 * 1024 * 1024) {
        this.$message.error('图片大小不能超过 5MB')
        return false
      }
      return true
    },
    handleUploadSuccess(res) {
      if (res.code === 200) {
        this.form.image = res.data.url
        this.$message.success('图片上传成功')
      } else {
        this.$message.error(res.msg || '图片上传失败')
      }
    },
    submit() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        const data = {
          title: this.form.title,
          category: this.form.category,
          description: this.form.description,
          image: this.form.image
        }
        if (this.isLost) {
          data.lostLocation = this.form.location
          data.lostDate = this.form.date
        } else {
          data.foundLocation = this.form.location
          data.foundDate = this.form.date
        }
        this.submitting = true
        const request = this.isLost ? addLost(data) : addFound(data)
        request.then(() => {
          this.$message.success(this.isLost ? '失物信息发布成功' : '招领信息发布成功')
          this.$router.push('/')
        }).finally(() => {
          this.submitting = false
        })
      })
    }
  }
}
</script>

<style scoped>
.form {
  margin-top: 22px;
  max-width: 720px;
}

.uploader-empty {
  width: 160px;
  height: 120px;
  border: 1px dashed #c0c4cc;
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #909399;
  cursor: pointer;
  background: #fafafa;
}

.uploader-empty i {
  font-size: 26px;
  margin-bottom: 6px;
}

.preview {
  width: 160px;
  height: 120px;
  object-fit: cover;
  border-radius: 6px;
}
</style>
