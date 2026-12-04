module.exports = {
  plugins: {
    'postcss-pxtorem': {
      rootValue: 37.5, // 设计稿宽度为 375px 时（移动端），1rem = 37.5px
      propList: ['*'], // 所有属性都转 rem
      selectorBlackList: ['.pc-'], // PC 端样式不转 rem（自定义前缀）
      minPixelValue: 2 // 小于 2px 不转换
    }
  }
}
