<script setup lang="ts">
import { ref } from 'vue'

interface Host {
  setBoolean(key: string, value: boolean): void
  setInt(key: string, value: number): void
  close(): void
}

interface Settings {
  automationsAllowedInOverlays: boolean
  considerInvulnerability: boolean
  elytraDurabilityAlertMode: number
  elytraAutoOpen: boolean
  stallAlertMode: number
  stallAlertMethod: number
  stallLimitPitch: boolean
  stallAutoThrust: boolean
  voidAlertMode: number
  voidLimitPitch: boolean
  voidAutoThrust: boolean
  voidAutoPitch: boolean
  sinkRateAlertMode: number
  sinkRateAlertMethod: number
  sinkRateLimitPitch: boolean
  sinkRateAutoThrust: boolean
  sinkRateAutoPitch: boolean
  obstacleAlertMode: number
  obstacleAlertMethod: number
  obstacleLimitPitch: boolean
  obstacleAutoThrust: boolean
  obstacleAutoPitch: boolean
  altitudeLossAlert: boolean
  altitudeLossAlertMethod: number
  belowGlideSlopeAlertMode: number
  belowGlideSlopeAlertMethod: number
  fireworkExplosiveAlert: boolean
  fireworkLockExplosive: boolean
  fireworkLockObstacles: boolean
}

const props = defineProps<{
  initial: Settings
  initialTab: number
  host: Host
}>()

const tabLabels = ['通用', '失速', '虚空', '下沉', '障碍', '下滑', '烟花']
const alertModeLabels = ['警告 + 注意', '警告', '注意', '关闭']
const alertMethodLabels = ['屏幕 + 声音', '仅声音', '仅屏幕']
const tab = ref<number>(props.initialTab)

const automationsAllowed = ref<boolean>(props.initial.automationsAllowedInOverlays)
const considerInvulnerability = ref<boolean>(props.initial.considerInvulnerability)
const elytraDurabilityAlertMode = ref<number>(props.initial.elytraDurabilityAlertMode)
const elytraAutoOpen = ref<boolean>(props.initial.elytraAutoOpen)
const stallAlertMode = ref<number>(props.initial.stallAlertMode)
const stallAlertMethod = ref<number>(props.initial.stallAlertMethod)
const stallLimitPitch = ref<boolean>(props.initial.stallLimitPitch)
const stallAutoThrust = ref<boolean>(props.initial.stallAutoThrust)
const voidAlertMode = ref<number>(props.initial.voidAlertMode)
const voidLimitPitch = ref<boolean>(props.initial.voidLimitPitch)
const voidAutoThrust = ref<boolean>(props.initial.voidAutoThrust)
const voidAutoPitch = ref<boolean>(props.initial.voidAutoPitch)
const sinkRateAlertMode = ref<number>(props.initial.sinkRateAlertMode)
const sinkRateAlertMethod = ref<number>(props.initial.sinkRateAlertMethod)
const sinkRateLimitPitch = ref<boolean>(props.initial.sinkRateLimitPitch)
const sinkRateAutoThrust = ref<boolean>(props.initial.sinkRateAutoThrust)
const sinkRateAutoPitch = ref<boolean>(props.initial.sinkRateAutoPitch)
const obstacleAlertMode = ref<number>(props.initial.obstacleAlertMode)
const obstacleAlertMethod = ref<number>(props.initial.obstacleAlertMethod)
const obstacleLimitPitch = ref<boolean>(props.initial.obstacleLimitPitch)
const obstacleAutoThrust = ref<boolean>(props.initial.obstacleAutoThrust)
const obstacleAutoPitch = ref<boolean>(props.initial.obstacleAutoPitch)
const altitudeLossAlert = ref<boolean>(props.initial.altitudeLossAlert)
const altitudeLossAlertMethod = ref<number>(props.initial.altitudeLossAlertMethod)
const belowGlideSlopeAlertMode = ref<number>(props.initial.belowGlideSlopeAlertMode)
const belowGlideSlopeAlertMethod = ref<number>(props.initial.belowGlideSlopeAlertMethod)
const fireworkExplosiveAlert = ref<boolean>(props.initial.fireworkExplosiveAlert)
const fireworkLockExplosive = ref<boolean>(props.initial.fireworkLockExplosive)
const fireworkLockObstacles = ref<boolean>(props.initial.fireworkLockObstacles)

function onAutomationsAllowed(value: boolean) {
  automationsAllowed.value = value
  props.host.setBoolean('automationsAllowedInOverlays', value)
}

function onConsiderInvulnerability(value: boolean) {
  considerInvulnerability.value = value
  props.host.setBoolean('considerInvulnerability', value)
}

function onElytraMode(value: number) {
  elytraDurabilityAlertMode.value = value
  props.host.setInt('elytraDurabilityAlertMode', value)
}

function onElytraAutoOpen(value: boolean) {
  elytraAutoOpen.value = value
  props.host.setBoolean('elytraAutoOpen', value)
}

function onStallAlertMode(value: number) {
  stallAlertMode.value = value
  props.host.setInt('stallAlertMode', value)
}

function onStallAlertMethod(value: number) {
  stallAlertMethod.value = value
  props.host.setInt('stallAlertMethod', value)
}

function onStallLimitPitch(value: boolean) {
  stallLimitPitch.value = value
  props.host.setBoolean('stallLimitPitch', value)
}

function onStallAutoThrust(value: boolean) {
  stallAutoThrust.value = value
  props.host.setBoolean('stallAutoThrust', value)
}

function onVoidAlertMode(value: number) {
  voidAlertMode.value = value
  props.host.setInt('voidAlertMode', value)
}

function onVoidLimitPitch(value: boolean) {
  voidLimitPitch.value = value
  props.host.setBoolean('voidLimitPitch', value)
}

function onVoidAutoThrust(value: boolean) {
  voidAutoThrust.value = value
  props.host.setBoolean('voidAutoThrust', value)
}

function onVoidAutoPitch(value: boolean) {
  voidAutoPitch.value = value
  props.host.setBoolean('voidAutoPitch', value)
}

function onSinkRateAlertMode(value: number) {
  sinkRateAlertMode.value = value
  props.host.setInt('sinkRateAlertMode', value)
}

function onSinkRateAlertMethod(value: number) {
  sinkRateAlertMethod.value = value
  props.host.setInt('sinkRateAlertMethod', value)
}

function onSinkRateLimitPitch(value: boolean) {
  sinkRateLimitPitch.value = value
  props.host.setBoolean('sinkRateLimitPitch', value)
}

function onSinkRateAutoThrust(value: boolean) {
  sinkRateAutoThrust.value = value
  props.host.setBoolean('sinkRateAutoThrust', value)
}

function onSinkRateAutoPitch(value: boolean) {
  sinkRateAutoPitch.value = value
  props.host.setBoolean('sinkRateAutoPitch', value)
}

function onObstacleAlertMode(value: number) {
  obstacleAlertMode.value = value
  props.host.setInt('obstacleAlertMode', value)
}

function onObstacleAlertMethod(value: number) {
  obstacleAlertMethod.value = value
  props.host.setInt('obstacleAlertMethod', value)
}

function onObstacleLimitPitch(value: boolean) {
  obstacleLimitPitch.value = value
  props.host.setBoolean('obstacleLimitPitch', value)
}

function onObstacleAutoThrust(value: boolean) {
  obstacleAutoThrust.value = value
  props.host.setBoolean('obstacleAutoThrust', value)
}

function onObstacleAutoPitch(value: boolean) {
  obstacleAutoPitch.value = value
  props.host.setBoolean('obstacleAutoPitch', value)
}

function onAltitudeLossAlert(value: boolean) {
  altitudeLossAlert.value = value
  props.host.setBoolean('altitudeLossAlert', value)
}

function onAltitudeLossAlertMethod(value: number) {
  altitudeLossAlertMethod.value = value
  props.host.setInt('altitudeLossAlertMethod', value)
}

function onBelowGlideSlopeAlertMode(value: number) {
  belowGlideSlopeAlertMode.value = value
  props.host.setInt('belowGlideSlopeAlertMode', value)
}

function onBelowGlideSlopeAlertMethod(value: number) {
  belowGlideSlopeAlertMethod.value = value
  props.host.setInt('belowGlideSlopeAlertMethod', value)
}

function onFireworkExplosiveAlert(value: boolean) {
  fireworkExplosiveAlert.value = value
  props.host.setBoolean('fireworkExplosiveAlert', value)
}

function onFireworkLockExplosive(value: boolean) {
  fireworkLockExplosive.value = value
  props.host.setBoolean('fireworkLockExplosive', value)
}

function onFireworkLockObstacles(value: boolean) {
  fireworkLockObstacles.value = value
  props.host.setBoolean('fireworkLockObstacles', value)
}

function onClose() {
  props.host.close()
}
</script>

<template>
  <hub theme="modern">
    <div direction="row" class="header">
      <label role="heading" class="grow">FlightAssistant 设置</label>
      <button id="save-close" variant="primary" @click="onClose">保存并返回</button>
    </div>

    <tabs id="fa-tabs" :items="tabLabels" :selected="tab" @select="tab = $event" />

    <div v-if="tab === 0" direction="column" class="page" gap="xs">
      <div direction="row" class="row">
        <label class="grow">允许自动化（自动驾驶和飞行保护）在 GUI 中运行</label>
        <toggle id="automations-allowed" :value="automationsAllowed" @change="onAutomationsAllowed" />
      </div>
      <div direction="row" class="row">
        <label class="grow">考虑无敌状态</label>
        <toggle id="consider-invulnerability" :value="considerInvulnerability" @change="onConsiderInvulnerability" />
      </div>
      <div direction="row" class="row">
        <label class="grow">鞘翅耐久警报</label>
        <dropdown class="control" id="elytra-mode" :items="alertModeLabels" :selected="elytraDurabilityAlertMode" @select="onElytraMode" />
      </div>
      <div direction="row" class="row">
        <label class="grow">自动打开鞘翅</label>
        <toggle id="elytra-auto-open" :value="elytraAutoOpen" @change="onElytraAutoOpen" />
      </div>
    </div>

    <div v-if="tab === 1" direction="column" class="page" gap="xs">
      <div direction="row" class="row">
        <label class="grow">失速警报</label>
        <dropdown class="control" id="stall-mode" :items="alertModeLabels" :selected="stallAlertMode" @select="onStallAlertMode" />
      </div>
      <div direction="row" class="row">
        <label class="grow">警报方式</label>
        <dropdown class="control" id="stall-method" :items="alertMethodLabels" :selected="stallAlertMethod" @select="onStallAlertMethod" />
      </div>
      <div direction="row" class="row">
        <label class="grow">限制俯仰</label>
        <toggle id="stall-limit-pitch" :value="stallLimitPitch" @change="onStallLimitPitch" />
      </div>
      <div direction="row" class="row">
        <label class="grow">自动推力</label>
        <toggle id="stall-auto-thrust" :value="stallAutoThrust" @change="onStallAutoThrust" />
      </div>
    </div>

    <div v-if="tab === 2" direction="column" class="page" gap="xs">
      <div direction="row" class="row">
        <label class="grow">虚空警报</label>
        <dropdown class="control" id="void-mode" :items="alertModeLabels" :selected="voidAlertMode" @select="onVoidAlertMode" />
      </div>
      <div direction="row" class="row">
        <label class="grow">限制俯仰</label>
        <toggle id="void-limit-pitch" :value="voidLimitPitch" @change="onVoidLimitPitch" />
      </div>
      <div direction="row" class="row">
        <label class="grow">自动推力</label>
        <toggle id="void-auto-thrust" :value="voidAutoThrust" @change="onVoidAutoThrust" />
      </div>
      <div direction="row" class="row">
        <label class="grow">自动俯仰</label>
        <toggle id="void-auto-pitch" :value="voidAutoPitch" @change="onVoidAutoPitch" />
      </div>
    </div>

    <div v-if="tab === 3" direction="column" class="page" gap="xs">
      <div direction="row" class="row">
        <label class="grow">下沉率警报</label>
        <dropdown class="control" id="sink-mode" :items="alertModeLabels" :selected="sinkRateAlertMode" @select="onSinkRateAlertMode" />
      </div>
      <div direction="row" class="row">
        <label class="grow">警报方式</label>
        <dropdown class="control" id="sink-method" :items="alertMethodLabels" :selected="sinkRateAlertMethod" @select="onSinkRateAlertMethod" />
      </div>
      <div direction="row" class="row">
        <label class="grow">限制俯仰</label>
        <toggle id="sink-limit-pitch" :value="sinkRateLimitPitch" @change="onSinkRateLimitPitch" />
      </div>
      <div direction="row" class="row">
        <label class="grow">自动推力</label>
        <toggle id="sink-auto-thrust" :value="sinkRateAutoThrust" @change="onSinkRateAutoThrust" />
      </div>
      <div direction="row" class="row">
        <label class="grow">自动俯仰</label>
        <toggle id="sink-auto-pitch" :value="sinkRateAutoPitch" @change="onSinkRateAutoPitch" />
      </div>
    </div>

    <div v-if="tab === 4" direction="column" class="page" gap="xs">
      <div direction="row" class="row">
        <label class="grow">障碍物警报</label>
        <dropdown class="control" id="obstacle-mode" :items="alertModeLabels" :selected="obstacleAlertMode" @select="onObstacleAlertMode" />
      </div>
      <div direction="row" class="row">
        <label class="grow">警报方式</label>
        <dropdown class="control" id="obstacle-method" :items="alertMethodLabels" :selected="obstacleAlertMethod" @select="onObstacleAlertMethod" />
      </div>
      <div direction="row" class="row">
        <label class="grow">限制俯仰</label>
        <toggle id="obstacle-limit-pitch" :value="obstacleLimitPitch" @change="onObstacleLimitPitch" />
      </div>
      <div direction="row" class="row">
        <label class="grow">自动推力</label>
        <toggle id="obstacle-auto-thrust" :value="obstacleAutoThrust" @change="onObstacleAutoThrust" />
      </div>
      <div direction="row" class="row">
        <label class="grow">自动俯仰</label>
        <toggle id="obstacle-auto-pitch" :value="obstacleAutoPitch" @change="onObstacleAutoPitch" />
      </div>
    </div>

    <div v-if="tab === 5" direction="column" class="page" gap="xs">
      <div direction="row" class="row">
        <label class="grow">高度损失警报</label>
        <toggle id="altitude-loss-alert" :value="altitudeLossAlert" @change="onAltitudeLossAlert" />
      </div>
      <div direction="row" class="row">
        <label class="grow">高度损失警报方式</label>
        <dropdown class="control" id="altitude-loss-method" :items="alertMethodLabels" :selected="altitudeLossAlertMethod" @select="onAltitudeLossAlertMethod" />
      </div>
      <div direction="row" class="row">
        <label class="grow">下滑道警报</label>
        <dropdown class="control" id="glide-mode" :items="alertModeLabels" :selected="belowGlideSlopeAlertMode" @select="onBelowGlideSlopeAlertMode" />
      </div>
      <div direction="row" class="row">
        <label class="grow">下滑道警报方式</label>
        <dropdown class="control" id="glide-method" :items="alertMethodLabels" :selected="belowGlideSlopeAlertMethod" @select="onBelowGlideSlopeAlertMethod" />
      </div>
    </div>

    <div v-if="tab === 6" direction="column" class="page" gap="xs">
      <div direction="row" class="row">
        <label class="grow">爆炸警报</label>
        <toggle id="firework-explosive" :value="fireworkExplosiveAlert" @change="onFireworkExplosiveAlert" />
      </div>
      <div direction="row" class="row">
        <label class="grow">锁定爆炸</label>
        <toggle id="firework-lock-explosive" :value="fireworkLockExplosive" @change="onFireworkLockExplosive" />
      </div>
      <div direction="row" class="row">
        <label class="grow">锁定障碍物</label>
        <toggle id="firework-lock-obstacles" :value="fireworkLockObstacles" @change="onFireworkLockObstacles" />
      </div>
    </div>
  </hub>
</template>

<style scoped>
.header {
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-sm);
}
.grow {
  flex-grow: 1;
}
.page {
  flex-grow: 1;
}
.row {
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-sm);
}
.control {
  width: var(--size-lg);
}
</style>
