package com.testwise.service;
import org.openqa.selenium.*;
import org.openqa.selenium.logging.LogType;
import org.springframework.stereotype.Service;
import org.languagetool.JLanguageTool;
import org.languagetool.language.AmericanEnglish;
import java.util.*;
@Service
public class PageChecks {
    public Object images(WebDriver d){return js(d,"""
        return Array.from(document.images).slice(0,200).map(i=>({src:i.currentSrc||i.src,status:!i.complete||(!i.currentSrc&&i.loading==='lazy')?'UNVERIFIED':i.naturalWidth>0?'WORKING':'BROKEN'}));
        """);}
    public Object accessibility(WebDriver d){return js(d,"""
        const issues=[]; if(!document.documentElement.lang) issues.push('Missing document language');
        document.querySelectorAll('img:not([alt])').forEach(e=>issues.push('Missing image alt: '+e.src));
        document.querySelectorAll('input:not([type=hidden]),select,textarea').forEach(e=>{if(!e.labels?.length&&!e.getAttribute('aria-label')&&!e.getAttribute('aria-labelledby'))issues.push('Potential missing accessible label: '+(e.name||e.type));});
        return issues.slice(0,100);
        """);}
    public Object forms(WebDriver d){return js(d,"""
        return Array.from(document.forms).slice(0,30).map(f=>({fields:f.elements.length,emptyFormValid:f.checkValidity(),review:Array.from(f.querySelectorAll('input[type=email],input[type=password]')).filter(e=>!e.required).map(e=>'Review optional '+e.type+' field')}));
        """);}
    public Object performance(WebDriver d){return js(d,"""
        const n=performance.getEntriesByType('navigation')[0];return n?{durationMs:n.duration,domContentLoadedMs:n.domContentLoadedEventEnd,loadEventMs:n.loadEventEnd,transferBytes:n.transferSize}:{};
        """);}
    public Object responsive(WebDriver d){List<Object> r=new ArrayList<>(); Dimension original=d.manage().window().getSize();try{for(int w:new int[]{390,768,1440}){d.manage().window().setSize(new Dimension(w,900));r.add(js(d,"return {viewport:innerWidth,documentWidth:document.documentElement.scrollWidth,overflow:document.documentElement.scrollWidth>innerWidth};"));}}finally{d.manage().window().setSize(original);}return r;}
    public Object logs(WebDriver d){return d.manage().logs().get(LogType.BROWSER).getAll().stream().filter(e->e.getLevel().intValue()>=900).limit(100).map(e->Map.of("level",e.getLevel().getName(),"message",e.getMessage())).toList();}
    public Object grammar(WebDriver d) throws Exception {String text=d.findElement(By.tagName("body")).getText();text=text.substring(0,Math.min(6000,text.length()));JLanguageTool tool=new JLanguageTool(new AmericanEnglish());return tool.check(text).stream().limit(100).map(m->Map.of("message",m.getMessage(),"offset",m.getFromPos(),"suggestions",m.getSuggestedReplacements())).toList();}
    private Object js(WebDriver d,String s){return ((JavascriptExecutor)d).executeScript(s);}
}
