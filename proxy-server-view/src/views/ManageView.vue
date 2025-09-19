<template>
  <div>
    <div style="height: 50%;overflow-y: scroll">
      <span>客户端信息</span>
      <el-table border :data="parentList" row-key="clientChannelId" highlight-current-row>
        <el-table-column label="客户端" prop="clientAddress" align="center"/>
        <el-table-column label="活跃通道" align="center">
          <template #default="{ row }">
            <el-button @click="getChannelList(row.clientChannelId)" type="text">{{row.activeChannelCount}}</el-button>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center">
          <template #default="{ row }">
            <el-button @click="disconnectRow(row.clientChannelId)" type="text">断开</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div style="height: 50%;margin-top: 10%;overflow-y: scroll">
      <span>已连接通道</span>
      <el-table border :data="childList" row-key="proxyChannelId">
        <el-table-column label="通道id" show-overflow-tooltip prop="proxyChannelId" align="center"/>
        <el-table-column label="服务代理端口" show-overflow-tooltip prop="proxyPort" align="center"/>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import {onMounted, onUnmounted, ref} from "vue";

onMounted(() => {
  timer = setInterval(() => {
    getClientList();
  }, 5000)
})

onUnmounted(() => {
  clearInterval(timer)
})

import {channelList, clientList, disconnect} from "@/api";
import {ElMessage, ElMessageBox} from "element-plus";

let parentList = ref([])
let childList = ref([])
let timer:number;

function getClientList() {
  clientList({}).then(res => {
    if (res.code == 200) {
      parentList.value = res.data
      if (res.data.length > 0) {
        let firstClient = res.data[0];
        if (firstClient.activeChannelCount > 0) {
          getChannelList(firstClient.clientChannelId);
        }
      } else {
        childList = ref([])
      }
    }
  })
}

function getChannelList(clientId:string) {
  channelList({clientChannelId: clientId}).then(res => {
    if (res.code == 200) {
      childList.value = res.data;
    }
  })
}

function disconnectRow(clientId:string) {
  ElMessageBox.confirm('确认断开该通道?', '提示',{confirmButtonText: '确认', cancelButtonText: '取消', type: 'warning'}).then(() => {
    disconnect({clientChannelId: clientId}).then(res => {
      if (res.code == 200) {
        ElMessage.success('已断开客户端连接')
        getClientList();
      }
    })
  })
}
</script>

<style>

</style>
