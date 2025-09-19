<template>
  <main style="display: ruby">

    <el-divider direction="vertical" style="height: 100%"/>

    <el-form :model="form" label-width="120px">
      <el-form-item label="认证口令">
        <el-input v-model="form.name" style="width: auto" type="password" show-password/>
        <el-button @click="loginSubmit" type="primary">登录</el-button>
      </el-form-item>
    </el-form>
  </main>
</template>

<script setup lang="ts">
import {ref} from "vue";
import {login} from "@/api/index"
import {ElMessage} from "element-plus";
import router from "@/router";
import {loginStore} from "@/stores/loginStore";

const isLogin = loginStore();
let form = ref({name: ""})

function loginSubmit() {
  if (form.value.name) {
    let param = {token: form.value.name};
    login(param).then(res => {
      if (res.code == 200) {
        ElMessage.success("认证成功")
        isLogin.setLogin();
        router.push("manage")
      }
    })
  }
}
</script>

<style scoped>

</style>
