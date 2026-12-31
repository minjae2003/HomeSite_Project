package com.jachiclass.app.data;

import com.jachiclass.app.data.model.ApiResponse;
import com.jachiclass.app.data.model.AppVersionInfo;
import com.jachiclass.app.data.model.BoardPage;
import com.jachiclass.app.data.model.Comment;
import com.jachiclass.app.data.model.HomeData;
import com.jachiclass.app.data.model.LikeResult;
import com.jachiclass.app.data.model.LoginResult;
import com.jachiclass.app.data.model.Member;
import com.jachiclass.app.data.model.NotificationPage;
import com.jachiclass.app.data.model.PostDetail;
import com.jachiclass.app.data.model.UnreadCount;
import com.jachiclass.app.data.model.WebSession;

import retrofit2.Call;
import retrofit2.http.DELETE;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * 서버 API 목록 (Eclipse 프로젝트의 api.ApiServlet과 1:1).
 * 주소는 BASE_URL(.../HomeSite_Project/ 또는 https://jachiclass.com/) 뒤에 붙는다. 앞에 / 를 붙이지 않는다.
 */
public interface ApiService {

    @FormUrlEncoded
    @POST("api/auth/login")
    Call<ApiResponse<LoginResult>> login(@Field("id") String id,
                                         @Field("password") String password,
                                         @Field("device") String device);

    /** 앱 로그인을 먼저 지우므로 토큰을 직접 넘긴다 ("Bearer 토큰") */
    @POST("api/auth/logout")
    Call<ApiResponse<Object>> logout(@Header("Authorization") String authorization);

    @GET("api/me")
    Call<ApiResponse<Member>> me();

    @GET("api/home")
    Call<ApiResponse<HomeData>> home();

    /** board: ALL, BEST, FREE, TIP, QNA, RECIPE, NOTICE / tab: 공지일 때 ALL, EVENT / null 값은 보내지 않음 */
    @GET("api/boards")
    Call<ApiResponse<BoardPage>> boards(@Query("board") String board,
                                        @Query("tab") String tab,
                                        @Query("page") int page,
                                        @Query("keyword") String keyword);

    @GET("api/boards/{num}")
    Call<ApiResponse<PostDetail>> post(@Path("num") int num);

    @GET("api/boards/{num}/comments")
    Call<ApiResponse<Comment.Page>> comments(@Path("num") int num);

    @FormUrlEncoded
    @POST("api/boards/{num}/comments")
    Call<ApiResponse<Comment.Page>> writeComment(@Path("num") int num, @Field("content") String content);

    /** 글 삭제 (글쓴이 본인 또는 관리자) */
    @DELETE("api/boards/{num}")
    Call<ApiResponse<Object>> deletePost(@Path("num") int num);

    @DELETE("api/boards/{num}/comments/{commentNum}")
    Call<ApiResponse<Comment.Page>> deleteComment(@Path("num") int num, @Path("commentNum") int commentNum);

    @POST("api/boards/{num}/like")
    Call<ApiResponse<LikeResult>> like(@Path("num") int num);

    /** 앱 안 웹 화면 로그인용 일회용 주소. next: 사이트 안 경로 (예: /freeboard/writeForm.jsp) */
    @FormUrlEncoded
    @POST("api/auth/web-session")
    Call<ApiResponse<WebSession>> webSession(@Field("next") String next);

    @GET("api/notifications")
    Call<ApiResponse<NotificationPage>> notifications(@Query("page") int page);

    @POST("api/notifications/{num}/read")
    Call<ApiResponse<UnreadCount>> readNotification(@Path("num") int notiNum);

    @POST("api/notifications/read-all")
    Call<ApiResponse<UnreadCount>> readAllNotifications();

    @GET("api/app/version")
    Call<ApiResponse<AppVersionInfo>> appVersion();

    /** 이 기기의 푸시 토큰(FCM) 등록. 빈 값이면 이 기기 푸시 끄기 */
    @FormUrlEncoded
    @POST("api/push/token")
    Call<ApiResponse<Object>> pushToken(@Field("token") String token);
}
