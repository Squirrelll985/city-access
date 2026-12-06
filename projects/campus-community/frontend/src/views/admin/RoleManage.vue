<template>
  <div class="page-container">
    <div
      v-motion
      :initial="{ opacity: 0, y: -20 }"
      :enter="{ opacity: 1, y: 0, transition: { duration: 500 } }"
      class="flex items-center justify-between mb-6"
    >
      <div>
        <h1 class="text-2xl font-bold gradient-text">角色权限</h1>
        <p class="text-gray-500 dark:text-gray-400 mt-1">管理角色与菜单权限分配</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openRoleDialog()">新增角色</el-button>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
      <div
        v-motion
        :initial="{ opacity: 0, x: -20 }"
        :enter="{ opacity: 1, x: 0, transition: { duration: 500 } }"
        class="glass-card p-4 lg:col-span-1"
        v-loading="roleLoading"
      >
        <h3 class="font-semibold mb-3">角色列表</h3>
        <div class="space-y-2">
          <div
            v-for="role in roles"
            :key="role.id"
            class="role-item p-3 rounded-xl cursor-pointer transition-all flex items-center justify-between"
            :class="{ active: selectedRole?.id === role.id }"
            @click="selectRole(role)"
          >
            <div>
              <p class="font-medium">{{ role.roleName }}</p>
              <p class="text-xs text-gray-400 mt-0.5">{{ role.roleCode }}</p>
            </div>
            <div class="flex gap-1" @click.stop>
              <el-button link type="primary" size="small" @click="openRoleDialog(role)">编辑</el-button>
              <el-button link type="danger" size="small" @click="handleDeleteRole(role.id)">删除</el-button>
            </div>
          </div>
        </div>
        <el-empty v-if="!roleLoading && !roles.length" description="暂无角色" :image-size="60" />
      </div>

      <div
        v-motion
        :initial="{ opacity: 0, x: 20 }"
        :enter="{ opacity: 1, x: 0, transition: { delay: 100, duration: 500 } }"
        class="glass-card p-5 lg:col-span-2"
        v-loading="menuLoading"
      >
        <div v-if="selectedRole" class="flex items-center justify-between mb-4">
          <h3 class="font-semibold">
            「{{ selectedRole.roleName }}」菜单权限
          </h3>
          <el-button type="primary" :loading="saving" @click="handleSaveMenus">保存权限</el-button>
        </div>
        <p v-else class="text-gray-400 text-center py-16">请选择一个角色来分配菜单权限</p>

        <el-tree
          v-if="selectedRole"
          ref="treeRef"
          :data="menuTree"
          show-checkbox
          node-key="id"
          :props="{ label: 'menuName', children: 'children' }"
          :default-checked-keys="checkedMenuIds"
          default-expand-all
        />
      </div>
    </div>

    <el-dialog v-model="roleDialogVisible" :title="editingRoleId ? '编辑角色' : '新增角色'" width="450px" destroy-on-close>
      <el-form ref="formRef" :model="roleForm" :rules="roleRules" label-position="top">
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="roleForm.roleName" />
        </el-form-item>
        <el-form-item label="角色编码" prop="roleCode">
          <el-input v-model="roleForm.roleCode" :disabled="!!editingRoleId" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="roleForm.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="roleSaving" @click="handleSaveRole">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import type { ElTree } from 'element-plus'
import { getRoles, getMenus, getRoleMenus, assignRoleMenus, createRole, updateRole, deleteRole } from '@/api/post'
import type { Role, MenuItem } from '@/types'

const roleLoading = ref(false)
const menuLoading = ref(false)
const saving = ref(false)
const roleSaving = ref(false)
const roles = ref<Role[]>([])
const menuTree = ref<MenuItem[]>([])
const selectedRole = ref<Role | null>(null)
const checkedMenuIds = ref<number[]>([])
const treeRef = ref<InstanceType<typeof ElTree>>()
const roleDialogVisible = ref(false)
const editingRoleId = ref<number>()
const formRef = ref<FormInstance>()

const roleForm = reactive({
  roleName: '',
  roleCode: '',
  description: '',
})

const roleRules: FormRules = {
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  roleCode: [{ required: true, message: '请输入角色编码', trigger: 'blur' }],
}

async function loadRoles() {
  roleLoading.value = true
  try {
    const res = await getRoles()
    roles.value = res.data
  } finally {
    roleLoading.value = false
  }
}

async function loadMenus() {
  const res = await getMenus()
  menuTree.value = res.data
}

async function selectRole(role: Role) {
  selectedRole.value = role
  menuLoading.value = true
  try {
    const res = await getRoleMenus(role.id)
    checkedMenuIds.value = res.data.map((m) => m.id)
    treeRef.value?.setCheckedKeys(checkedMenuIds.value)
  } finally {
    menuLoading.value = false
  }
}

async function handleSaveMenus() {
  if (!selectedRole.value || !treeRef.value) return
  saving.value = true
  try {
    const checked = treeRef.value.getCheckedKeys(false) as number[]
    const halfChecked = treeRef.value.getHalfCheckedKeys() as number[]
    await assignRoleMenus(selectedRole.value.id, [...checked, ...halfChecked])
    ElMessage.success('权限保存成功')
  } finally {
    saving.value = false
  }
}

function openRoleDialog(role?: Role) {
  editingRoleId.value = role?.id
  roleForm.roleName = role?.roleName || ''
  roleForm.roleCode = role?.roleCode || ''
  roleForm.description = role?.description || ''
  roleDialogVisible.value = true
}

async function handleSaveRole() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  roleSaving.value = true
  try {
    if (editingRoleId.value) {
      await updateRole(editingRoleId.value, roleForm)
      ElMessage.success('更新成功')
    } else {
      await createRole(roleForm)
      ElMessage.success('创建成功')
    }
    roleDialogVisible.value = false
    loadRoles()
  } finally {
    roleSaving.value = false
  }
}

async function handleDeleteRole(id: number) {
  await ElMessageBox.confirm('确定删除该角色？', '警告', { type: 'warning' })
  await deleteRole(id)
  ElMessage.success('删除成功')
  if (selectedRole.value?.id === id) selectedRole.value = null
  loadRoles()
}

onMounted(async () => {
  await Promise.all([loadRoles(), loadMenus()])
})
</script>

<style scoped>
.role-item:hover {
  background: rgba(99, 102, 241, 0.06);
}
.role-item.active {
  background: rgba(99, 102, 241, 0.12);
  border-left: 3px solid #6366f1;
}
</style>
