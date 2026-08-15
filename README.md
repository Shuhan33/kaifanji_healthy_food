# 开饭记 / KaiFanJi

中文 | [English](#kaifanji--meal-log)

本地优先的 Android 饮食记录应用：用桌面小组件「开饭 / 记食材 / 餐馆」，按时间自动归入早午晚餐，并用内置食材库估算营养。

> **本项目主要由 AI（Cursor Agent）协助生成与迭代。** 请自行审阅代码与营养数据后再用于个人记录；营养值为近似参考，不能替代专业医疗建议。

## 功能概览

- **待入账 → 开饭**：先记食材，再一键入账当前餐次
- **桌面小组件**：开饭、记食材、餐馆估算；接近目标时背景变色
- **常用 / 模板 / 文字输入**；可选烹饪方式粗调（蒸煮 / 炒 / 炸）
- **包装营养表**：手填或选照片 OCR（中文营养表）
- **餐馆预设套餐** + 可微调
- **报表**：日 / 7 天 / 30 天、达标日历、结构洞察、CSV 导出
- **本地备份 JSON**；无账号、默认离线

## 打开工程

1. 用 Android Studio 打开本仓库根目录  
2. 等待 Gradle Sync  
3. 连接模拟器或真机，点击 Run  

最低 Android 8.0（API 26）。

## 技术栈

Kotlin · Jetpack Compose · Room · Glance App Widget · DataStore · ML Kit（中文文字识别）

## 许可与声明

个人学习 / 自用项目。食材成分数据为近似值，生成与维护过程使用了 AI。

---

# KaiFanJi / Meal Log

[中文](#开饭记--kaifanji) | English

A local-first Android food logging app with a home-screen widget (**Start meal / Add food / Restaurant**), automatic meal-type by time of day, and on-device nutrition estimates from a built-in Chinese food catalog.

> **This project was largely generated and iterated with AI (Cursor Agent).** Review the code and nutrition data before relying on it. Values are approximate and not medical advice.

## Features

- Pending basket → commit as one meal  
- Widget + goal-aware coloring  
- Frequent foods, meal templates, free-text parsing  
- Optional cooking-method adjustment  
- Packaged-food labels (manual or photo OCR)  
- Restaurant presets  
- Reports: calendar, insights, CSV export  
- Local JSON backup; no account required  

## Open in Android Studio

Open the repo root, sync Gradle, run on API 26+.

## Stack

Kotlin, Jetpack Compose, Room, Glance, DataStore, ML Kit Chinese text recognition.

## Note

Personal / learning project. Food composition data is approximate. Development used AI assistance.
