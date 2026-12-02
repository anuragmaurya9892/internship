package com.demo.tags;

import jakarta.servlet.jsp.tagext.TagSupport;

public class RepeatTag extends TagSupport {
    private int times;
    public void setTimes(int times) { this.times = times; }

    @Override public int doStartTag()  { return (times > 0) ? EVAL_BODY_INCLUDE : SKIP_BODY; }
    @Override public int doAfterBody() { return (--times > 0) ? EVAL_BODY_AGAIN : SKIP_BODY; }
    @Override public int doEndTag()    { return EVAL_PAGE; }
}
// <my:repeat times="3">Hi </my:repeat>   ->   Hi Hi Hi
