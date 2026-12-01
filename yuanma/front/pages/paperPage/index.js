// const app = getApp();
import {request} from '../../request/index.js'
import {config} from '../../request/config'
Page({
  data: {
    tableData: [],
    item:[],
    index:0,
    hasNext:true,
    checked:false,
    option: '',
    form: [],
    text: '',
    name: '',
    radioData: [],
    paper:{},
    msg:'',
  },
  onLoad() {
    this.getData();
  },
  getData() {
    request({
      url: '/toupiaobiaotiInfo/front'
    }).then(res=>{
        let result = res.data;
        const tableData = []
        result.forEach(item=>{
          if(item.xuanxiangInfoList&&item.xuanxiangInfoList.length>0){
            const options = [];
            item.xuanxiangInfoList.forEach(option=>{
              options.push({answer:option.xuanxiangmingcheng,answerId:option.id})
            })
            tableData.push({questionId:item.id,name:item.name,options})
          }
        })
        this.setData({
          tableData: tableData,
          option: []
        })
        if(tableData.length>0){
          this.setData({
            index:0,
            item:tableData[this.data.index],
          })
        }
        if(tableData.length>this.data.index+1){
          this.setData({
            hasNext:true
          })
        }else{
          this.setData({
            hasNext:false
          })
        }
      })
  },
  next(){
    const current = this.data.tableData[this.data.index]
    let flag = false;
    for (let item of this.data.radioData) {
      if (item.questionId == current.questionId) {
        flag = true;
      }
    }
    if(flag){
      this.setData({
        checked:false,
        index:this.data.index+1,
        item:this.data.tableData[this.data.index+1],
      })
      if(this.data.tableData.length>this.data.index+1){
        this.setData({
          hasNext:true
        })
      }else{
        this.setData({
          hasNext:false
        })
      }
    }else{
      wx.showToast({
        title: '请选择答案',
        icon: 'none',
      })
    }
  },
  radioChange(e) {
    let ans = {};
    // 选择的答案
    let userAnswer = parseInt(e.detail.value.split("+")[1]);
    let questionId = parseInt(e.detail.value.split("+")[0]);
    ans.userAnswer = userAnswer;
    ans.questionId = questionId;
    let flag = false;
    for (let item of this.data.radioData) {
      if (item.questionId === questionId) {
        item.userAnswer = userAnswer;
        flag = true;
      }
    }
    if (flag === false) {
      this.data.radioData.push(ans);
    }
    console.log(this.data.radioData);
  },

  submit() {
    const current = this.data.tableData[this.data.index]
    let flag = false;
    for (let item of this.data.radioData) {
      if (item.questionId == current.questionId) {
        flag = true;
      }
    }
    if(flag){
    this.showWindows();
    }else{
      wx.showToast({
        title: '请选择答案',
        icon: 'none',
      })
    }
  },

  // 弹框
  showWindows() {
    const that = this;
    let user = wx.getStorageSync('user');
    wx.showModal({
      title: '投票完毕',
      content: '非常感谢您参与本次投票！',
      success (res) {
        if (res.confirm) {
          request({
            url: '/scoreInfo/calculateScore', data:{userId:user.id,userAnswerListVoList:that.data.radioData}, method:"POST"
          }).then(res=>{
            const result = res.data;
            wx.navigateTo({
              url: '/pages/score/index?id='+result.id,
            });
           })
        }
      }
    })
  }
})
