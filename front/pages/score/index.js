import {request} from "../../request/index.js";
import {config} from '../../request/config';
import {formatTime,formatNumber,addTime} from "../../utils/util"
import * as echarts from '../../component/ec-canvas/echarts';
var colorArr = ["#EEC900", "#4876FF", "#ff6100",
"#7DC67D", "#E17572", "#7898AA", "#C35CFF", "#33BCBA", "#C28F5C",
"#FF8533", "#6E6E6E", "#428BCA", "#5cb85c", "#FF674F", "#E9967A",
"#66CDAA", "#00CED1", "#9F79EE", "#CD3333", "#FFC125", "#32CD32",
"#00BFFF", "#68A2D5", "#FF69B4", "#DB7093", "#CD3278", "#607B8B"]
function init(canvas, width, height,recordData,that) {
  let myMap = echarts.init(canvas, null, {
    width: width,
    height: height
  });
  canvas.setChart(myMap);
  request({url: '/scoreInfo/resultEcharts/'+recordData}).then(res => {
    const data = res.data
    const inName = data[0]
    const inMax = data[1]
    const value = data[2]
    const indicator = []
    inName.forEach((item,index)=>{
      indicator.push({name:item,max:inMax[index]})
    })
    var option = {
      radar: {
        indicator:indicator
      },
      series: [
        {
          type: 'radar',
          data: [
            {
              value: value,
            }
          ]
        }
      ]
    };
    myMap.setOption(option);
  })
  return myMap
}
function initDetail(canvas, width, height,data,index,color) {
  let value = [];
  let dataIndex = data[0][index];
  Object.keys(dataIndex).forEach(item=>{
    value.push({value: dataIndex[item],name:item})
  })
  let myMap = echarts.init(canvas, null, {
    width: width,
    height: height
  });
  canvas.setChart(myMap);
  const option = {
    color:colorArr,
    series: [
      {
        type: 'pie',
        stillShowZeroSum: false,
        label: {
          show: false,
          position: 'center'
        },
        data: value
      }
    ]
  };
  myMap.setOption(option)
  return myMap
}
function initDetail2(canvas, width, height,data,index,color) {
  let value = [];
  let dataIndex = data[0][index];
  let x = [];
  Object.keys(dataIndex).forEach(item=>{
    x.push(item)
    value.push(dataIndex[item])
  })
  let myMap = echarts.init(canvas, null, {
    width: width,
    height: height
  });
  canvas.setChart(myMap);
  const labelRight = {
    position: 'right'
  };
  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    grid:{
      top: 40,
      height:'50%'
    },
    xAxis: {
      type: 'value',
      position: 'top',
      splitLine: {
        lineStyle: {
          type: 'dashed'
        }
      }
    },
    yAxis: {
      type: 'category',
      axisLine: { show: false },
      axisLabel: { show: false },
      axisTick: { show: false },
      splitLine: { show: false },
      data: x
    },
    series: [
      {
        type: 'bar',
        stack: 'Total',
        barWidth : 10,//柱图宽度
        label: {
          show: true,
          formatter: '{b}'
        },
        data:value
      }
    ]
  };
  myMap.setOption(option)
  return myMap
}

Page({
  /**
   * 页面的初始数据
   */
  data: {
    total:0,
    ec: {
    },
    ec2: {
    },
    colorArr,
    dataList: [],
    echartsData : [],
    recordData:0,
  },
  echartInit(e) {
    let recordData=e.target.dataset.record;
    init(e.detail.canvas, e.detail.width, e.detail.height,recordData,this);
 },
 echartInitDetail(e) {
  let data=e.target.dataset.record;
  let index=e.target.dataset.index;
  let color=e.target.dataset.color;
  initDetail(e.detail.canvas, e.detail.width, e.detail.height,data,index,color);
},
echartInitDetail2(e) {
  let data=e.target.dataset.record;
  let index=e.target.dataset.index;
  let color=e.target.dataset.color;
  initDetail2(e.detail.canvas, e.detail.width, e.detail.height,data,index,color);
},
  onLoad:function(options){
    const id = options.id;
    this.setData({
      recordData:id
    })
    this.echartInitDetail;
    this.echartInit;
    request({url: '/scoreInfo/resultEcharts/'+id}).then(res => {
      let data = res.data
      let keysArr = [];
      let valueArr = [];
      Object.keys(data[0]).forEach(item=>{
        let itemArr = [];
        let valueItemArr = [];
        Object.keys(data[0][item]).forEach(item2=>{
          itemArr.push(item2)
          valueItemArr.push(data[0][item][item2])
        })
        keysArr.push(itemArr);
        valueArr.push(valueItemArr);
      })
      data.push(keysArr)
      data.push(valueArr)
      var sumArr = []
      valueArr.forEach(item=>{
        var sum = 0
        item.forEach(item2=>{
          sum += item2
        })
        sumArr.push(sum)
      })
      let tongjiArr = [];
      valueArr.forEach((item,index)=>{
        let tongjiItemArr = [];
        item.forEach(item2=>{
          tongjiItemArr.push((item2/sumArr[index]).toFixed(2));
        })
        tongjiArr.push(tongjiItemArr);
      })
      data.push(sumArr)
      data.push(tongjiArr)
      
      this.setData({ 
        echartsData:data,
      });
       
    });
  },
  again(){
    wx.switchTab({
      url: '/pages/paperPage/index',
      success: function (e) {
        var page = getCurrentPages().pop();
        if (page == undefined || page == null) return;
        page.onLoad();
      }
    })
  },
})