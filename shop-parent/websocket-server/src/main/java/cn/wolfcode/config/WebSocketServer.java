package cn.wolfcode.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Component;

import javax.websocket.*;
import javax.websocket.server.PathParam;
import javax.websocket.server.ServerEndpoint;
import java.util.concurrent.ConcurrentHashMap;

@Getter
@Setter
//相当于@RequestMapping，只是下面这个使用ws请求而不是http
@ServerEndpoint("/{uuid}")
@Component
public class WebSocketServer {
	private Session session;
	public static ConcurrentHashMap<String, WebSocketServer> clients = new ConcurrentHashMap<>();

	@OnOpen
	public void onOpen(Session session, @PathParam("uuid") String uuid) {
		System.out.println("客户端连接===>" + uuid);
		this.session = session;
		clients.put(uuid, this);
	}

	@OnClose
	public void onClose(@PathParam("uuid") String uuid) {
		clients.remove(uuid);
	}

	@OnError
	public void onError(Throwable error) {
		error.printStackTrace();
	}

	//客户端给服务端发送消息时触发，发送的消息用msg接收, 项目不用
	@OnMessage
	public void onMessage(String msg) {
		System.out.println(msg);
	}
}