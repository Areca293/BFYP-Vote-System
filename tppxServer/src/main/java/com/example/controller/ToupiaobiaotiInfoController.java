package com.example.controller;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.poi.excel.ExcelUtil;
import cn.hutool.poi.excel.ExcelWriter;
import com.example.common.Result;
import com.example.common.ResultCode;
import com.example.entity.ToupiaobiaotiInfo;
import com.example.dao.ToupiaobiaotiInfoDao;
import com.example.entity.XuanxiangInfo;
import com.example.service.ToupiaobiaotiInfoService;
import com.example.exception.CustomException;
import com.example.common.ResultCode;
import com.example.vo.*;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.example.service.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import cn.hutool.core.util.StrUtil;
import org.springframework.web.multipart.MultipartFile;
import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping(value = "/toupiaobiaotiInfo")
public class ToupiaobiaotiInfoController {

    @Resource
    private ToupiaobiaotiInfoService toupiaobiaotiInfoService;
	@Resource
    private ToupiaobiaotiInfoDao toupiaobiaotiInfoDao;

    @PostMapping
    public Result<ToupiaobiaotiInfo> add(@RequestBody ToupiaobiaotiInfoVo toupiaobiaotiInfo) {

		//mixmajixami
		toupiaobiaotiInfoService.add(toupiaobiaotiInfo);
        return Result.success(toupiaobiaotiInfo);
    }

	//youtixing1
    //youtixing2

    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        toupiaobiaotiInfoService.delete(id);
        return Result.success();
    }
    @PostMapping("/submitAnswer")
    public Result submitAnswer(@RequestBody BiaotixuanxiangVo biaotiXuanxiangVo) {
        toupiaobiaotiInfoService.submitAnswer(biaotiXuanxiangVo);
        return Result.success();
    }
    @GetMapping("/getAnswersByQuestionId/{questionId}")
    public Result<List<XuanxiangInfo>> getAnswersByQuestionId(@PathVariable Long questionId) {
        List<XuanxiangInfo> questionAnswersVos = toupiaobiaotiInfoService.getAnswersByQuestionId(questionId);
        return Result.success(questionAnswersVos);
    }

    @GetMapping("/front")
    public Result<List<QuestionInfoVo>> front() {
        return Result.success(toupiaobiaotiInfoService.frontFindAll());
    }
    @PutMapping
    public Result update(@RequestBody ToupiaobiaotiInfoVo toupiaobiaotiInfo) {
        toupiaobiaotiInfoService.update(toupiaobiaotiInfo);
        return Result.success();
    }
    //@PutMapping("/update2")
//    public Result update2(@RequestBody ToupiaobiaotiInfoVo toupiaobiaotiInfo) {
//        toupiaobiaotiInfoService.update2(toupiaobiaotiInfo);
//        return Result.success();
//    }
    @GetMapping("/{id}")
    public Result<ToupiaobiaotiInfo> detail(@PathVariable Long id) {
        ToupiaobiaotiInfo toupiaobiaotiInfo = toupiaobiaotiInfoService.findById(id);
        return Result.success(toupiaobiaotiInfo);
    }
    @GetMapping("/changeStatus/{id}")
    public Result<ToupiaobiaotiInfo> changeStatus(@PathVariable Long id) {
        toupiaobiaotiInfoService.changeStatus(id);
        return Result.success();
    }


    @GetMapping
    public Result<List<ToupiaobiaotiInfoVo>> all() {
        return Result.success(toupiaobiaotiInfoService.findAll());
    }

    @GetMapping("/page/{name}")
    public Result<PageInfo<ToupiaobiaotiInfoVo>> page(@PathVariable String name,
                                                @RequestParam(defaultValue = "1") Integer pageNum,
                                                @RequestParam(defaultValue = "5") Integer pageSize,
                                                HttpServletRequest request) {
        return Result.success(toupiaobiaotiInfoService.findPage(name, pageNum, pageSize, request));
    }

	 @GetMapping("/pageqt/{name}")
    public Result<PageInfo<ToupiaobiaotiInfoVo>> pageqt(@PathVariable String name,
                                                @RequestParam(defaultValue = "1") Integer pageNum,
                                                @RequestParam(defaultValue = "8") Integer pageSize,
                                                HttpServletRequest request) {
        return Result.success(toupiaobiaotiInfoService.findPageqt(name, pageNum, pageSize, request));
    }

   // @PostMapping("/register")
//    public Result<ToupiaobiaotiInfo> register(@RequestBody ToupiaobiaotiInfo toupiaobiaotiInfo) {
//        if (StrUtil.isBlank(toupiaobiaotiInfo.getName()) || StrUtil.isBlank(toupiaobiaotiInfo.getPassword())) {
//            throw new CustomException(ResultCode.PARAM_ERROR);
//        }
//        return Result.success(toupiaobiaotiInfoService.add(toupiaobiaotiInfo));
//    }

    /**
    * 批量通过excel添加信息
    * @param file excel文件
    * @throws IOException
    */
    @PostMapping("/upload")
    public Result upload(MultipartFile file) throws IOException {

        List<ToupiaobiaotiInfo> infoList = ExcelUtil.getReader(file.getInputStream()).readAll(ToupiaobiaotiInfo.class);
        if (!CollectionUtil.isEmpty(infoList)) {
            // 处理一下空数据
            List<ToupiaobiaotiInfo> resultList = infoList.stream().filter(x -> ObjectUtil.isNotEmpty(x.getBiaoti())).collect(Collectors.toList());
            for (ToupiaobiaotiInfo info : resultList) {
                toupiaobiaotiInfoService.add(info);
            }
        }
        return Result.success();
    }
	//yoxutonxgjitu
    @GetMapping("/getExcelModel")
    public void getExcelModel(HttpServletResponse response) throws IOException {
        // 1. 生成excel
        Map<String, Object> row = new LinkedHashMap<>();
		row.put("biaoti", "A标题");

		row.put("status", "是");
		row.put("level", "toupiaobiaoti");

        List<Map<String, Object>> list = CollUtil.newArrayList(row);

        // 2. 写excel
        ExcelWriter writer = ExcelUtil.getWriter(true);
        writer.write(list, true);

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;charset=utf-8");
        response.setHeader("Content-Disposition","attachment;filename=toupiaobiaotiInfoModel.xlsx");

        ServletOutputStream out = response.getOutputStream();
        writer.flush(out, true);
        writer.close();
        IoUtil.close(System.out);
    }
	@GetMapping("/getExcel")
    public void getExcel(HttpServletResponse response) throws IOException {
        // 1. 生成excel
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("biaoti", "A标题");


        row.put("status", "是");
        row.put("level", "权限");
        List<Map<String, Object>> list = CollUtil.newArrayList(row);
        List<Map<String, Object>> daochuexcellist = toupiaobiaotiInfoDao.daochuexcel();
        Map<String, Double> typeMap = new HashMap<>();
        for (Map<String, Object> map : daochuexcellist) {
            list.add(map);
        }
        // 2. 写excel
        ExcelWriter writer = ExcelUtil.getWriter(true);
        writer.write(list, true);

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;charset=utf-8");
        response.setHeader("Content-Disposition","attachment;filename=toupiaobiaotiInfo.xlsx");

        ServletOutputStream out = response.getOutputStream();
        writer.flush(out, true);
        writer.close();
        IoUtil.close(System.out);
    }
	private void getPieData(String name, List<EchartsData> pieList, Map<String, Double> dataMap) {
        EchartsData pieData = new EchartsData();
        EchartsData.Series series = new EchartsData.Series();

        Map<String, String> titleMap = new HashMap<>(2);
        titleMap.put("text", name);
        pieData.setTitle(titleMap);

        series.setName(name + "比例");
        series.setType("pie");
        series.setRadius("55%");

        List<Object> objects = new ArrayList<>();
        List<Object> legendList = new ArrayList<>();
        for (String key : dataMap.keySet()) {
            Double value = dataMap.get(key);
            objects.add(new JSONObject().putOpt("name", key).putOpt("value", value));
            legendList.add(key);
        }
        series.setData(objects);

        pieData.setSeries(Collections.singletonList(series));
        Map<String, Boolean> map = new HashMap<>();
        map.put("show", true);
        pieData.setTooltip(map);

        Map<String, Object> legendMap = new HashMap<>(4);
        legendMap.put("orient", "vertical");
        legendMap.put("x", "left");
        legendMap.put("y", "center");
        legendMap.put("data", legendList);
        pieData.setLegend(legendMap);

        pieList.add(pieData);
    }

    private void getBarData(String name, List<EchartsData> barList, Map<String, Double> dataMap) {
        EchartsData barData = new EchartsData();
        EchartsData.Series series = new EchartsData.Series();

        List<Object> seriesObjs = new ArrayList<>();
        List<Object> xAxisObjs = new ArrayList<>();
        for (String key : dataMap.keySet()) {
            Double value = dataMap.get(key);
            xAxisObjs.add(key);
            seriesObjs.add(value);
        }

        series.setType("bar");
        series.setName(name);
        series.setData(seriesObjs);
        barData.setSeries(Collections.singletonList(series));

        Map<String, Object> xAxisMap = new HashMap<>(1);
        xAxisMap.put("data", xAxisObjs);
        barData.setxAxis(xAxisMap);

        barData.setyAxis(new HashMap<>());

        Map<String, Object> legendMap = new HashMap<>(1);
        legendMap.put("data", Collections.singletonList(name));
        barData.setLegend(legendMap);

        Map<String, Boolean> map = new HashMap<>(1);
        map.put("show", true);
        barData.setTooltip(map);

        Map<String, String> titleMap = new HashMap<>(1);
        titleMap.put("text", name);
        barData.setTitle(titleMap);

        barList.add(barData);
    }
}
