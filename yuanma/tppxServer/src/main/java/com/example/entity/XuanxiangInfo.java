package com.example.entity;

import javax.persistence.*;
import java.util.List;

@Table(name = "xuanxiang_info")
public class XuanxiangInfo extends Account {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "biaotiID")
	private String biaotiID;
	@Column(name = "xuanxiangmingcheng")
	private String xuanxiangmingcheng;

	@Column(name = "addtime")
	private String addtime;

	//gextsexttpzidxuan

	//public String getFileIds() {
//		return fileIds;
//	}
//
//	public void setFileIds(String fileIds) {
//		this.fileIds = fileIds;
//	}


	public String getBiaotiID() {
        return biaotiID;
    }
    public void setBiaotiID(String biaotiID) {
		this.biaotiID = biaotiID;
    }
	public String getXuanxiangmingcheng() {
        return xuanxiangmingcheng;
    }
    public void setXuanxiangmingcheng(String xuanxiangmingcheng) {
		this.xuanxiangmingcheng = xuanxiangmingcheng;
    }


	public String getAddtime() {
        return addtime;
    }
    public void setAddtime(String addtime) {
        this.addtime = addtime == null ? null : addtime.trim();
    }

	public void setId(Long id) {
		this.id = id;
	}
	public Long getId() {
		return this.id;
	}

}
