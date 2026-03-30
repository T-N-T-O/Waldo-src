package ca.ubc.cpsc210.waldo.waldowebservice;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import ca.ubc.cpsc210.waldo.exceptions.WaldoException;
import ca.ubc.cpsc210.waldo.model.Waldo;
import ca.ubc.cpsc210.waldo.util.LatLon;

public class WaldoService {

	// FOR STUDENTS
	//
	// public WaldoService() {
	// // Complete the implementation of this constructor
	// }
	//
	// public List<Waldo> getWaldos() {
	// // Complete the implementation of this method
	// }
	//
	// public List<Waldo> getRandomWaldos(int numberToGenerate) {
	// // Complete the implementation of this method
	// }
	// END FOR STUDENTS

	// This list is for generated Waldos, not the users
	private List<Waldo> waldos;

	private final static LatLon BROADWAY_GRANVILLE = new LatLon(49.263772,
			-123.138371);
	// 49.234692
	private final static LatLon KERRISDALE = new LatLon(49.235, -123.1627401);

	private final static String WALDO_WEB_SERVICE_URL = "http://kramer.nss.cs.ubc.ca:8080/";

	private String key;
	private String userName;

	public WaldoService() {
		waldos = new ArrayList<Waldo>();
		key = null;
	}

	public String initSession(String nameToUse) {
		System.out.println("initSession");
		StringBuilder urlBuilder = new StringBuilder(WALDO_WEB_SERVICE_URL
				+ "initsession");
		if (nameToUse != null && nameToUse.length() > 0)
			urlBuilder.append("/" + nameToUse);
		String result = makeJSONQuery(urlBuilder);
		return parseInitializeResult(result);
	}

	public List<Waldo> getFixedWaldos() {
		waldos.clear();
		waldos.add(new Waldo("Waldo1", new Date(), KERRISDALE));
		waldos.add(new Waldo("Waldo2", new Date(), BROADWAY_GRANVILLE));
		return waldos;
	}

	public List<Waldo> getRandomWaldos(int numberToGenerate) {
		System.out.println("getRandomWaldos");
		waldos.clear();
		StringBuilder urlBuilder = new StringBuilder(WALDO_WEB_SERVICE_URL
				+ "getwaldos/" + key + "/" + numberToGenerate);
		String s = makeJSONQuery(urlBuilder);

		if (initError(s)) {
			initSession("");
			urlBuilder = new StringBuilder(WALDO_WEB_SERVICE_URL
					+ "getwaldos/" + key + "/" + numberToGenerate);
			s = makeJSONQuery(urlBuilder);
		}

		System.out.println("GetWaldos: " + s);
		waldos = parseRandomWaldos(s);
		return waldos;
	}

	public List<Waldo> getWaldos() {
		return waldos;
	}

	public List<String> getMessages() {
		StringBuilder urlBuilder = new StringBuilder(WALDO_WEB_SERVICE_URL
				+ "getmsgs/" + key + "/");
		String s = makeJSONQuery(urlBuilder);
		if (initError(s)) {
			initSession("");
			urlBuilder = new StringBuilder(WALDO_WEB_SERVICE_URL
					+ "getmsgs/" + key + "/");
			s = makeJSONQuery(urlBuilder);
		}
		return parseMessages(s);
	}

	private String parseInitializeResult(String s) {
		if (s.contains("ErrorNumber")) {
			int errorNumber = -1;
			String errorMsg = "";
			try {
				JSONObject obj = (JSONObject) new JSONTokener(s).nextValue();
				errorNumber = obj.getInt("ErrorNumber");
				errorMsg = obj.getString("ErrorString");
			} catch (JSONException e) {
				throw new WaldoException(
						"Unable to initialize Waldo service with error: <" + s
								+ ">");
			}
			throw new WaldoException(
					"Unable to initialize Waldo service. Error number: "
							+ errorNumber + ": " + errorMsg);

		}

		try {
			JSONObject obj = (JSONObject) new JSONTokener(s).nextValue();
			key = obj.getString("Key");
			userName = obj.getString("Name");
			System.out.println("Setting key and name to: " + key + " " + userName);
			return userName;
		} catch (JSONException e) {
			throw new WaldoException(
					"Unable to parse initialize result from Waldo: <" + s + ">");
		}
	}
	
	private boolean initError(String s) {
		if (s.contains("ErrorMessage"))
			return true;
		return false;
	}

	private List<String> parseMessages(String s) {
		List<String> messagesToReturn = new ArrayList<String>();

		try {
			JSONObject obj = (JSONObject) new JSONTokener(s).nextValue();
			if (obj != null) {
				JSONArray messages = obj.getJSONArray("Messages");
				if (messages == null)
					return messagesToReturn;
				for (int i = 0; i < messages.length(); i++) {
					JSONObject messageObj = messages.getJSONObject(i);
					String name = messageObj.getString("Name");
					String msg = messageObj.getString("Message");
					String result = new String(name + " says " + msg);
					messagesToReturn.add(result);
				}
				return messagesToReturn;
			}
		} catch (JSONException e) {
			return messagesToReturn;
		}
		return messagesToReturn;
	}

	private List<Waldo> parseRandomWaldos(String s) {

		JSONArray obj;
		try {
			obj = (JSONArray) new JSONTokener(s).nextValue();
			if (obj != null) {
				for (int i = 0; i < obj.length(); i++) {
					JSONObject waldoJSON = obj.getJSONObject(i);
					System.out.println("parseRandomWaldos: " + waldoJSON);
					String name = waldoJSON.getString("Name");
					JSONObject location = waldoJSON.getJSONObject("Loc");
					LatLon waldoLocation = new LatLon(
							location.getDouble("Lat"),
							location.getDouble("Long"));
					int timestamp = location.getInt("Tstamp");
					Waldo waldo = new Waldo(name, new Date(timestamp),
							waldoLocation);
					waldos.add(waldo);
				}
			}
		} catch (JSONException e) {
			throw new WaldoException("Unable to parse returned Waldos with: <"
					+ s + "> and JSONException is " + e.getMessage() + ">");
		}
		return waldos;
	}

	private String makeJSONQuery(StringBuilder urlBuilder) {
		try {
			System.out.println("make JSON query to Waldo");
			URL url = new URL(urlBuilder.toString());
			HttpURLConnection client = (HttpURLConnection) url.openConnection();
			// client.setRequestProperty("accept", "application/json");
			InputStream in = client.getInputStream();
			BufferedReader br = new BufferedReader(new InputStreamReader(in));
			String returnString = br.readLine();
			client.disconnect();
			System.out.println("return is " + returnString);
			return returnString;
		} catch (Exception e) {
			e.printStackTrace();
		}
		return null;
	}

}
